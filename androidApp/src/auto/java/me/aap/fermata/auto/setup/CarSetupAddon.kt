package me.aap.fermata.auto.setup

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass
import me.aap.fermata.AndroidPlatform
import me.aap.fermata.R
import me.aap.fermata.addon.Addon
import me.aap.fermata.addon.AddonContext
import me.aap.fermata.auto.install.ApkProvider
import me.aap.fermata.auto.install.LaunchResult
import me.aap.fermata.auto.install.ReleaseInfo
import me.aap.fermata.auto.install.bool
import me.aap.fermata.auto.install.downloadApk
import me.aap.fermata.auto.install.installedVersion
import me.aap.fermata.auto.install.launchClassic
import me.aap.fermata.auto.install.put
import me.aap.fermata.core.prefs.PrefStore
import me.aap.fermata.nav.IconRef
import me.aap.fermata.nav.Route
import me.aap.fermata.ui.component.LocalCarKeyboard
import me.aap.fermata.ui.component.PreferenceNote
import me.aap.fermata.ui.component.PreferenceRow
import me.aap.fermata.ui.component.PreferenceScreen

@Serializable
data object CarSetupRoute : Route

/** The first version to install: aa-proxy-wireless updates itself. Pinned, as it is not signed by us. */
private val PROXY = ReleaseInfo(
	packageName = "me.aap.aaproxy",
	name = "AA Proxy Wireless",
	version = "1.0.4",
	downloadUrl = "https://github.com/AndreyPavlenko/aa-proxy-wireless/releases/download/v1.0.4/" +
		"aa-proxy-wireless-1.0.4.apk",
	sizeBytes = 6_001_389,
	created = "",
	sha256 = "148662b41edcda0b3c3f42dddd2711c0bd95898c30b9b8665b5240bc2bb883e0"
)

private const val ANDROID_AUTO = "com.google.android.projection.gearhead"
private const val HEAD_UNIT_SERVER_PORT = 5277

/** [pref]: the user confirms the step, as the settings of other apps are not readable. */
private enum class Step(val title: Int, val text: Int, val action: Int, val pref: String? = null) {
	Install(R.string.car_setup_install, R.string.car_setup_install_text, R.string.car_setup_install_action),
	Proxy(R.string.car_setup_proxy, R.string.car_setup_proxy_text, R.string.car_setup_proxy_action, "proxy_ready"),
	Wireless(
		R.string.car_setup_wireless,
		R.string.car_setup_wireless_text,
		R.string.car_setup_aa_action,
		"wireless_aa_off"
	),
	Server(R.string.car_setup_server, R.string.car_setup_server_text, R.string.car_setup_aa_action)
}

/** Guides through the one-time setup of aa-proxy-wireless and Android Auto, one step at a time. */
object CarSetupAddon : Addon {
	override val id = "car_setup"
	override val name = "Connect to the car"
	override val icon = IconRef.Image { ICON.encodeToByteArray() }

	override fun PolymorphicModuleBuilder<Route>.routes() =
		subclass(CarSetupRoute::class, CarSetupRoute.serializer())

	override fun start(ctx: AddonContext) {
		if (AndroidPlatform.isTv) return
		ctx.launcher(id, name, icon, CarSetupRoute)
		ctx.screens { nav ->
			entry<CarSetupRoute> {
				PreferenceScreen(stringResource(R.string.car_setup_title), nav::back) {
					if (LocalCarKeyboard.current == null) {
						CarSetupScreen(ctx.prefs)
					} else {
						PreferenceNote(stringResource(R.string.car_setup_on_phone))
					}
				}
			}
		}
	}
}

/** Binding fails only while the server listens. Connecting instead would use up its only session. */
private fun isHeadUnitServerRunning() = runCatching {
	Socket().use { it.bind(InetSocketAddress(InetAddress.getLoopbackAddress(), HEAD_UNIT_SERVER_PORT)) }
}.isFailure

private fun androidAutoSettings() = Intent("$ANDROID_AUTO.SETTINGS").setPackage(ANDROID_AUTO)

@Composable
private fun CarSetupScreen(prefs: PrefStore) {
	val context = LocalContext.current.applicationContext
	val scope = rememberCoroutineScope()
	var installed by remember { mutableStateOf(installedVersion(context, PROXY.packageName) != null) }
	var server by remember { mutableStateOf(false) }
	var confirmed by remember {
		mutableStateOf(Step.entries.filterTo(HashSet()) { s -> s.pref?.let { prefs.bool(it) } == true }.toSet())
	}
	// A done step opened again.
	var opened by rememberSaveable { mutableStateOf<Step?>(null) }
	var job by remember { mutableStateOf<Job?>(null) }
	var progress by remember { mutableIntStateOf(0) }
	var message by remember { mutableStateOf<String?>(null) }

	LifecycleResumeEffect(Unit) {
		installed = installedVersion(context, PROXY.packageName) != null
		if (installed) message = null
		val check = scope.launch { server = withContext(Dispatchers.IO) { isHeadUnitServerRunning() } }
		onPauseOrDispose { check.cancel() }
	}

	fun failed(e: Throwable) = context.getString(R.string.auto_install_failed, e.message ?: e.javaClass.simpleName)

	fun open(intent: Intent?) {
		message = null
		runCatching { context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
			.onFailure { message = context.getString(R.string.car_setup_open_failed) }
	}

	fun install() {
		message = null
		progress = 0
		job = scope.launch {
			try {
				message = installProxy(context, prefs, { progress = it }, ::failed)
			} finally {
				job = null
			}
		}
	}

	fun isDone(s: Step) = when (s) {
		Step.Install -> installed
		Step.Server -> server
		else -> s in confirmed
	}

	fun confirm(s: Step) {
		s.pref?.let { prefs.put(it, true) }
		confirmed = confirmed + s
		opened = null
		message = null
	}

	val current = Step.entries.firstOrNull { !isDone(it) }
	PreferenceNote(stringResource(R.string.car_setup_intro))
	Step.entries.forEachIndexed { i, s ->
		val done = isDone(s)
		val state = stringResource(
			when {
				done -> R.string.auto_install_step_done
				s == current -> R.string.auto_install_step_current
				else -> R.string.auto_install_step_pending
			}
		)
		val expanded = s == current || (done && s == opened)
		PreferenceRow(
			when {
				done -> Icons.Filled.CheckCircle
				s == current -> Icons.Filled.RadioButtonChecked
				else -> Icons.Filled.RadioButtonUnchecked
			},
			"${i + 1}. ${stringResource(s.title)}",
			Modifier.semantics(mergeDescendants = true) { stateDescription = state },
			summary = if (expanded) stringResource(s.text) else null,
			enabled = done || s == current,
			onClick = if (done && s != Step.Install) {
				{ opened = s.takeIf { it != opened } }
			} else {
				null
			}
		)
		if (expanded) {
			// Aligned with the text of the row.
			FlowRow(Modifier.padding(start = 66.dp, end = 16.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
				Button({
					when (s) {
						Step.Install -> job?.cancel() ?: install()
						Step.Proxy -> open(context.packageManager.getLaunchIntentForPackage(PROXY.packageName))
						Step.Wireless, Step.Server -> open(androidAutoSettings())
					}
				}) {
					Text(
						if (s == Step.Install && job != null) {
							stringResource(R.string.auto_install_downloading, progress)
						} else {
							stringResource(s.action)
						}
					)
				}
				if (s.pref != null && !done) {
					OutlinedButton({ confirm(s) }) { Text(stringResource(R.string.car_setup_confirm)) }
				}
			}
			if (s == current) message?.let { PreferenceNote(it, true) }
		}
	}
	if (current == null) PreferenceNote(stringResource(R.string.car_setup_ready))
}

/** Returns the message to show, if any. */
private suspend fun installProxy(
	context: Context,
	prefs: PrefStore,
	onProgress: (Int) -> Unit,
	failed: (Throwable) -> String
): String? {
	downloadApk(context, PROXY) { done, total -> if (total > 0) onProgress((done * 100 / total).toInt()) }
		.onFailure { return failed(it) }
	return when (val r = launchClassic(context, ApkProvider.updateUri(context), prefs)) {
		LaunchResult.Launched -> null
		LaunchResult.NeedsUnknownSourcesPermission -> context.getString(R.string.auto_install_unknown_sources)
		is LaunchResult.Failed -> failed(r.error)
	}
}

/** Material `directions_car`. */
private const val ICON =
	"""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FF000000" android:pathData="M18.92,6.01C18.72,5.42 18.16,5 17.5,5h-11c-0.66,0 -1.21,0.42 -1.42,1.01L3,12v8c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-1h12v1c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-8l-2.08,-5.99zM6.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5S5.67,13 6.5,13s1.5,0.67 1.5,1.5S7.33,16 6.5,16zM17.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5zM5,11l1.5,-4.5h11L19,11H5z"/></vector>"""
