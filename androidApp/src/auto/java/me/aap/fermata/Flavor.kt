package me.aap.fermata

import me.aap.fermata.auto.CarLink
import me.aap.fermata.auto.addons.nav.NavAddon
import me.aap.fermata.auto.addons.speedcam.SpeedCamAddon
import me.aap.fermata.auto.install.AutoInstallAddon
import me.aap.fermata.auto.setup.CarSetupAddon

internal val flavorAddons = listOf(CarSetupAddon, NavAddon, SpeedCamAddon, AutoInstallAddon)

internal fun AndroidApp.flavorInit() = CarLink.init(this)
