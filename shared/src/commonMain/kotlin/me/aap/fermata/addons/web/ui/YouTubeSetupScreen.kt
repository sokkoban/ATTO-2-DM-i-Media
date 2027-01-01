package me.aap.fermata.addons.web.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fermata.shared.generated.resources.Res
import fermata.shared.generated.resources.addons_install_failed
import fermata.shared.generated.resources.youtube_setup_add
import fermata.shared.generated.resources.youtube_setup_text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.aap.fermata.addons.web.RepoEntry
import me.aap.fermata.addons.web.YouTubeSetup
import me.aap.fermata.core.util.Log
import me.aap.fermata.ui.component.PreferenceNote
import me.aap.fermata.ui.component.PreferenceScreen
import org.jetbrains.compose.resources.stringResource

/** One button: finds the addon, asks as any addon installation does, installs and opens it. */
@Composable
internal fun YouTubeSetupScreen(setup: YouTubeSetup, onNavigateBack: () -> Unit) {
	var busy by remember { mutableStateOf(false) }
	var error by remember { mutableStateOf<String?>(null) }
	var consent by remember { mutableStateOf<RepoEntry?>(null) }

	fun run(block: suspend () -> Unit) {
		if (busy) return
		busy = true
		error = null
		setup.scope.launch {
			try {
				block()
			} catch (e: CancellationException) {
				throw e
			} catch (e: Exception) {
				Log.e(e) { "Failed to add YouTube" }
				error = e.message ?: e.toString()
			} finally {
				busy = false
			}
		}
	}

	PreferenceScreen(setup.name, onNavigateBack) {
		PreferenceNote(stringResource(Res.string.youtube_setup_text))
		error?.let { PreferenceNote(stringResource(Res.string.addons_install_failed, it), true) }
		if (busy) {
			LinearProgressIndicator(Modifier.padding(16.dp))
		} else {
			Button({ run { consent = setup.find() } }, Modifier.padding(16.dp)) {
				Text(stringResource(Res.string.youtube_setup_add))
			}
		}
	}
	consent?.let { e ->
		ConsentDialog(e, { consent = null }) {
			consent = null
			run { setup.install(e) }
		}
	}
}
