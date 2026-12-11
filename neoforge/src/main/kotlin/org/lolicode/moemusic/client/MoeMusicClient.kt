package org.lolicode.moemusic.client

import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.ModContainer
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.event.lifecycle.ClientStartedEvent
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import net.neoforged.neoforge.common.NeoForge
import org.lolicode.moemusic.MoeMusic
import org.lolicode.moemusic.MoeMusicNeoForgeBuildInfo
import org.lolicode.moemusic.platform.client.bootstrap.ClientConnectionCoordinator
import org.lolicode.moemusic.platform.client.bootstrap.ClientPluginIssuePresenter
import org.lolicode.moemusic.platform.client.bootstrap.ClientRuntimeBootstrap
import org.lolicode.moemusic.platform.client.bootstrap.ClientShortcutController
import org.lolicode.moemusic.platform.client.bootstrap.MoeMusicClientKeyBindingRegistry
import org.lolicode.moemusic.platform.client.bootstrap.MoeMusicClientKeyBindings
import org.lolicode.moemusic.platform.client.playback.ClientPlaybackHandler
import org.lolicode.moemusic.platform.client.ui.config.ConfigScreenAccess
import org.lolicode.moemusic.platform.client.ui.config.MoeMusicConfigScreen
import org.lolicode.moemusic.platform.client.network.ClientNetworkSetup
import org.lolicode.moemusic.platform.client.ui.NowPlayingHud
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

private const val CLOTH_CONFIG_MOD_ID: String = "cloth_config"

@Mod(value = MoeMusic.MOD_ID, dist = [Dist.CLIENT])
object MoeMusicClient {
    private lateinit var keyBindings: MoeMusicClientKeyBindings

    private val modContainer: ModContainer by lazy {
        ModList.get().getModContainerById(MoeMusic.MOD_ID).orElseThrow {
            IllegalStateException("Missing mod container for ${MoeMusic.MOD_ID}")
        }
    }

    init {
        MoeMusic.logger.info("MoeMusic client initializing...")

        ClientPlaybackHandler.initializeClientMetadata(MoeMusicNeoForgeBuildInfo.MOD_VERSION)

        ConfigScreenAccess.clear()
        if (ModList.get().isLoaded(CLOTH_CONFIG_MOD_ID)) {
            ConfigScreenAccess.register(MoeMusicConfigScreen::build)
            modContainer.registerExtensionPoint(
                IConfigScreenFactory::class.java,
            ) {
                IConfigScreenFactory { _, parent ->
                    ConfigScreenAccess.buildOrFallback(parent)
                }
            }
        }

        ClientNetworkSetup.register()

        MOD_BUS.addListener(::onRegisterKeyMappings)
        MOD_BUS.addListener(::onRegisterHudLayers)

        NeoForge.EVENT_BUS.addListener(::onClientStarted)
        NeoForge.EVENT_BUS.addListener(::onClientStopping)
        NeoForge.EVENT_BUS.addListener(::onClientLoggedIn)
        NeoForge.EVENT_BUS.addListener(::onClientLoggedOut)
        NeoForge.EVENT_BUS.addListener(::onClientTickPost)

        MoeMusic.logger.info("MoeMusic client initialized.")
    }

    private fun onRegisterKeyMappings(event: RegisterKeyMappingsEvent) {
        keyBindings = MoeMusicClientKeyBindingRegistry.register(
            registerCategory = { id ->
                KeyMapping.Category(id).also(event::registerCategory)
            },
            registerKeyMapping = { keyMapping ->
                event.register(keyMapping)
                keyMapping
            },
        )
    }

    private fun onRegisterHudLayers(event: RegisterHudLayersEvent) {
        event.registerBelowAll(
            Identifier.fromNamespaceAndPath(MoeMusic.MOD_ID, "now_playing"),
            NowPlayingHud::extractRenderState,
        )
    }

    private fun onClientStarted(event: ClientStartedEvent) {
        ClientRuntimeBootstrap.onClientStarted(
            configDir = FMLPaths.CONFIGDIR.get().resolve(MoeMusic.MOD_ID),
            gameDir = FMLPaths.GAMEDIR.get(),
        )
    }

    private fun onClientStopping(event: ClientStoppingEvent) {
        ClientRuntimeBootstrap.onClientStopping()
    }

    private fun onClientLoggedIn(event: ClientPlayerNetworkEvent.LoggingIn) {
        ClientNetworkSetup.advertiseClientChannels()
        if (!::keyBindings.isInitialized) return
        ClientConnectionCoordinator.onConnectionJoined(Minecraft.getInstance(), keyBindings.openGuiKey)
    }

    private fun onClientLoggedOut(event: ClientPlayerNetworkEvent.LoggingOut) {
        ClientConnectionCoordinator.onConnectionDisconnected()
    }

    private fun onClientTickPost(event: ClientTickEvent.Post) {
        val mc = Minecraft.getInstance()
        ClientPluginIssuePresenter.handleClientTick(mc)
        if (!::keyBindings.isInitialized) return
        ClientShortcutController.handleEndClientTick(mc, keyBindings)
    }
}
