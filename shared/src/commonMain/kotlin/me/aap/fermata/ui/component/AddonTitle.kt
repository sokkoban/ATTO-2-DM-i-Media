package me.aap.fermata.ui.component

import androidx.compose.runtime.Composable
import fermata.shared.generated.resources.Res
import fermata.shared.generated.resources.module_ai
import fermata.shared.generated.resources.module_auto_install
import fermata.shared.generated.resources.module_browser
import fermata.shared.generated.resources.module_car_setup
import fermata.shared.generated.resources.module_folders
import fermata.shared.generated.resources.module_media
import fermata.shared.generated.resources.module_navhints
import fermata.shared.generated.resources.module_playlists
import fermata.shared.generated.resources.module_speedcam
import fermata.shared.generated.resources.module_tv
import fermata.shared.generated.resources.nav_search
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val titles: Map<String, StringResource> = mapOf(
	"ai" to Res.string.module_ai,
	"auto_install" to Res.string.module_auto_install,
	"browser" to Res.string.module_browser,
	"car_setup" to Res.string.module_car_setup,
	"folders" to Res.string.module_folders,
	"mediastore" to Res.string.module_media,
	"navhints" to Res.string.module_navhints,
	"playlists" to Res.string.module_playlists,
	"search" to Res.string.nav_search,
	"speedcam" to Res.string.module_speedcam,
	"tv" to Res.string.module_tv
)

/** The translated title of the built-in addon or launcher [id], or its own [name]. */
@Composable
fun addonTitle(id: String, name: String): String = titles[id]?.let { stringResource(it) } ?: name
