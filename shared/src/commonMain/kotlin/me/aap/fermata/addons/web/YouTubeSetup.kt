package me.aap.fermata.addons.web

import fermata.shared.generated.resources.Res
import fermata.shared.generated.resources.ic_youtube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.aap.fermata.addon.Addon
import me.aap.fermata.addon.AddonContext
import me.aap.fermata.addons.web.ui.YouTubeSetupScreen
import me.aap.fermata.nav.IconRef
import me.aap.fermata.nav.Route

@Serializable
data object YouTubeSetupRoute : Route

/**
 * The YouTube tile until the JS addon is installed from the repository, where hardly anyone would find it.
 * It has the id of that addon, so installing replaces it and keeps its place on the home screen.
 */
internal class YouTubeSetup(private val installer: WebAddonInstaller) : Addon {
	override val id = ID
	override val name = "YouTube"
	override val icon = IconRef.Res(Res.drawable.ic_youtube)

	/** Outlives the screen, which is gone once the addon is installed. */
	val scope: CoroutineScope = MainScope()

	override fun start(ctx: AddonContext) {
		ctx.launcher(id, name, icon, YouTubeSetupRoute)
		ctx.screens { nav -> entry<YouTubeSetupRoute> { YouTubeSetupScreen(this@YouTubeSetup, nav::back) } }
	}

	suspend fun find(): RepoEntry = installer.find(ID) ?: throw IllegalStateException("No YouTube addon")

	suspend fun install(e: RepoEntry) {
		installer.install(e)
		withContext(Dispatchers.Main) { installer.manager.app.launch(ID) }
	}

	companion object {
		const val ID = "youtube"
	}
}
