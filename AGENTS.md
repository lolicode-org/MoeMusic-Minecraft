# AGENTS.md

This document serves as working guidance for AI agents and developers working on the MoeMusic Minecraft platform integrations (`platform/` repository).

## Project Baseline & Branch Strategy

- **Multi-Version Maintenance**: The repository uses separate Git branches to target different Minecraft versions (this worktree is `version/26.4`). The default branch always points to the latest supported Minecraft version.
- **Java Target Split**: Loader-facing modules like `:platform-common`, `:fabric`, and `:neoforge` compile at the Java level required by the target Minecraft version (Java 25 for Minecraft 26.1+, Java 21 for 1.21.1, and Java 17 for 1.20.1/1.19/1.18.2). The Java 17 targets should still be compiled with JDK 21 because some toolchains will not work with older JDKs, but the bytecode target should be set to 17.
- **Gradle Builds**: The platform build supports two dependency modes: local sibling composite build (`includeBuild("../shared")`) for development, and consuming published core artifacts from Maven repositories.

## Architecture Boundaries

- `:platform-common` adapts core music logic to Minecraft concepts: commands, permissions, networking handlers, audio output, client UI/HUD. This module is source-only and compiled directly into each loader module.
- `:fabric` owns Fabric-only bootstrap, lifecycle wiring, permission-provider bridge, and optional integrations (e.g., Mod Menu).
- `:neoforge` (and `:forge` on older branches) owns NeoForge-only bootstrap, lifecycle wiring, permission bridge, and config-screen integration.
- **Dependency Guard**: Keep loader-specific APIs and dependencies out of `:platform-common` unless the public API is truly loader-neutral.

## Minecraft Platform Adaptation Guidelines (Minecraft 26.4)

### Resource & Command Identifiers
- Use `net.minecraft.resources.Identifier` via `Identifier.fromNamespaceAndPath(namespace, path)` or `Identifier.parse(...)` (not `Identifier.of(...)`).

### Commands & Permissions
- Minecraft 26.4 validates and serializes command trees through `CommandBox` (`SuggestionBox` / `ParseBox`). Raw Brigadier argument types, suggestion lambdas, and requirement lambdas still compile but crash when a world loads:
  - Use Minecraft's serializable argument types (`StringArgument`, `IntegerArgument`, etc.) instead of Brigadier `StringArgumentType` / `IntegerArgumentType`.
  - Wrap server-side suggestion providers with `SuggestionProviders.serverOnly(...)` (or register a `SerializableCustomSuggestion`); never pass raw lambdas to `.suggests(...)`.
  - Never pass raw `Predicate<CommandSourceStack>` lambdas to `.requires(...)`. Route node requirements through `PermissionResolver.commandRequirement(...)` (backed by Fabric's `PermissionPredicates.custom(...)` on Fabric and omitted on NeoForge) and enforce `PermissionResolver.hasPermission(...)` inside every command execution handler so LuckPerms, singleplayer owners, and live config reloads work consistently across loaders.
- Vanilla permission checks use `permissions().hasPermission(Permission.HasCommandLevel(PermissionLevel.byId(level)))`.
- Use `org.lolicode.moemusic.platform.text.McText` helpers instead of direct vanilla text component constructors, and style interactive command output with `MutableComponent.withStyle { ... }`.

### GUI Ownership & Notifications
- Screen, overlay, toast, and HUD APIs live under `Minecraft.gui` / `Minecraft.gui.hud`.
- Shared client UI should use `org.lolicode.moemusic.platform.client.ui.MinecraftGuiAccess` (`mc.screen`, `mc.setScreen(...)`, `mc.overlay`).
- Toasts use `SystemToast.add(...)` / `SystemToast.addOrUpdate(...)` via `minecraft.gui.toastManager()`. Player overlay messages use `player.sendOverlayMessage(...)`.

### GUI & HUD Rendering
- Keep GUI/HUD rendering on Minecraft's `GuiGraphicsExtractor` pipeline; do not use raw OpenGL, `RenderSystem` state pokes, or classes under `com.mojang.blaze3d.opengl`.
- `Renderable.extractRenderState(GuiGraphicsExtractor)`, `Screen.extractRenderState(GuiGraphicsExtractor)`, Fabric `HudElement.extractRenderState(GuiGraphicsExtractor)`, and NeoForge `HudLayer.render(GuiGraphicsExtractor)` take only `GuiGraphicsExtractor`. Read mouse coordinates and timing from `graphics.mouseX()`, `graphics.mouseY()`, `graphics.partialTicks()`, and `graphics.deltaTracker()`.
- `GuiGraphicsExtractor` blit/draw methods take `GuiPipeline` constants (such as `GuiPipeline.TEXTURED`), not `RenderPipelines`.
- Submit text via `GuiGraphicsExtractor` helpers (`text`, `centeredText`, `textWithWordWrap`). For HUD transforms, use `GuiGraphicsExtractor.pose()` (`Matrix3x2fStack`: `pushMatrix()`, `translate()`, `rotate()`, `scale()`, `popMatrix()`).
- Custom screens should override `extractRenderState(GuiGraphicsExtractor)` and call `super.extractRenderState(context)` once without duplicating background extraction.
- HUD registration is loader-specific: Fabric uses `HudElementRegistry.attachElementBefore(...)` / `attachElementAfter(...)`, while NeoForge uses `RegisterHudLayersEvent` (`registerBelowAll` for the now-playing HUD).
- Custom Cloth Config entries extending `TooltipListEntry` override `extractRenderState(graphics, index, y, x, entryWidth, entryHeight, isHovered)` and `narrationPriority(NarrationTrigger)`.

### Dynamic Cover Art & Textures
- GUI colors passed to `GuiGraphicsExtractor` are packed ARGB integers; RGB-only literals render fully transparent.
- Runtime textures use `TextureResources.from2dImage(...)`, registered via `TextureManager.registerProvider(id, ExternalTextureProvider(resources))` and drawn with `blit(GuiPipeline.TEXTURED, id, ...)`.
- Register and release runtime cover textures on the Minecraft client thread (`Minecraft.execute { ... }`). Always close `NativeImage` immediately after `TextureResources.from2dImage(...)` uploads it to the GPU.
- `ExternalTextureProvider.releaseTexture(...)` is intentionally a no-op so externally owned textures survive resource reloads. Always close `TextureResources` explicitly after `TextureManager.release(id)` on cache eviction or registration failure.

### Input & Keybindings
- Minecraft uses SDL for keyboard input: use `InputConstants.Type.KEYBOARD` and `InputConstants.KEY_*` constants rather than literal numeric keycodes.
- Keybinding categories use `KeyMapping.Category` values (`id.toLanguageKey("key.category")` → `key.category.moemusic.general`). Fabric registers categories with `KeyMapping.Category.register(id)`, while NeoForge registers them via `RegisterKeyMappingsEvent.registerCategory(KeyMapping.Category(id))`.

## Networking Integration (Bad Packets)

- **Channel Declaration**: Bad Packets requires declaring S→C and C→S channels on *both* sides before registering receivers or sending packets.
- **Standby State**: Ensure any local transition to standby (due to instance lock wait or local disablement) halts client audio immediately and rejects incoming playback packets, even if the server has not acknowledged the state transition yet.

## Audio Integration (OpenAL)

- **Thread Context**: Background audio thread calls to OpenAL must bind the saved context handle first using `ALC10.alcMakeContextCurrent(handle)`.
- **State Cleanup**: Client audio state must be fully cleared on disconnect to prevent stale playback state from carrying over to world/main-menu transitions.

## Config & Settings Integration (Cloth Config)

- **Optional Runtime Dependency**: Cloth Config remains optional at runtime. Shared client UI must open settings through `ConfigScreenAccess` to fall back cleanly when the library is absent.
- **Structured Fields**: For structured repeated config rows, use `NestedListListEntry` to get native add/remove controls and validation without forcing users to type serialized strings.
- **Default Values**: Ensure config screens derive default values from config/plugin default constructors rather than pointing to the currently loaded instance, or the UI reset action will not function correctly.
