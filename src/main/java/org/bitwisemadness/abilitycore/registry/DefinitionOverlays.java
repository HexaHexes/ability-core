//? if neoforge {
package org.bitwisemadness.abilitycore.registry;

import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.jetbrains.annotations.Nullable;

/**
 * Datapack definition overlays on the built-in ability registry (issue #12's
 * data-map sub-part; the recorded verdict - data maps attached to built-in
 * entries, not a second JSON registry, so id sync semantics and the
 * client-requirement surface stay unchanged).
 *
 * <p>The overlay rides NeoForge's registry data maps: JSON at
 * {@code data/<ns>/data_maps/ability_core/abilities/definition_overlay.json},
 * registered with a <b>network codec</b> (non-mandatory) so clients sync it
 * and the menu renders the same merged definitions the server charges
 * against. Lookups are <b>live</b>: NeoForge refills the registry's data-map
 * store on datapack reload, so {@link #get} answers with fresh values on the
 * next lookup - no listener, no cache, no re-derivation.</p>
 *
 * <p>Registration happens on {@link RegisterDataMapTypesEvent} (mod bus).
 * The test seam {@link #installOverlaysForTests} mirrors
 * {@link AbilityRegistries#installRegistryForTests}.</p>
 */
@EventBusSubscriber(modid = AbilityCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DefinitionOverlays {

    /** {@code data/<ns>/data_maps/ability_core/abilities/<this>.json} */
    public static final ResourceLocation TYPE_ID =
            ResourceLocation.fromNamespaceAndPath(AbilityCore.MOD_ID, "definition_overlay");

    /** Per-id definition overlays, synced to clients (non-mandatory). */
    public static final DataMapType<AbilityDefinition, DefinitionOverlay> TYPE =
            DataMapType.builder(TYPE_ID, AbilityRegistries.ABILITY_REGISTRY_KEY, DefinitionOverlay.CODEC)
                    .synced(DefinitionOverlay.CODEC, false)
                    .build();

    @Nullable
    private static volatile Map<ResourceLocation, DefinitionOverlay> testOverlays;

    private DefinitionOverlays() {
    }

    @SubscribeEvent
    public static void onRegisterDataMapTypes(RegisterDataMapTypesEvent event) {
        event.register(TYPE);
    }

    /**
     * The overlay attached to this id, or null. Live read (never cached):
     * a datapack {@code /reload} changes the answer on the next lookup.
     */
    @Nullable
    public static DefinitionOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, DefinitionOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        Registry<AbilityDefinition> registry = AbilityRegistries.registry();
        if (registry == null) {
            return null;
        }
        return registry.getData(TYPE, ResourceKey.create(AbilityRegistries.ABILITY_REGISTRY_KEY, abilityId));
    }

    /**
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link AbilityRegistries#installRegistryForTests}); always reset in
     * teardown.
     */
    public static void installOverlaysForTests(@Nullable Map<ResourceLocation, DefinitionOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.registry;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.sync.DefinitionOverlaySync;
import org.bitwisemadness.abilitycore.sync.NetworkRegistration;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/^*
 * Datapack definition overlays on the built-in ability registry (issue #12's
 * data-map sub-part; the recorded verdict - overlays attach to built-in
 * entries, not a second JSON registry, so id sync semantics and the
 * client-requirement surface stay unchanged).
 *
 * <p>This line's carrier: forge 1.20.1 has no registry data maps, so the
 * SAME datapack file NeoForge's DataMapLoader scans
 * ({@code data/<ns>/data_maps/ability_core/abilities/definition_overlay.json})
 * loads through a reload listener and lives in a map here. Lookups stay
 * <b>live</b>: a datapack {@code /reload} installs fresh values for the
 * next lookup - one map swap, no per-read cache.</p>
 *
 * <p>NeoForge syncs this map to clients inside its data-map protocol
 * ({@code .synced(CODEC, false)}); this line pushes it explicitly instead:
 * on login and after every reload, over the core channel
 * ({@link DefinitionOverlaySync}) - so the menu renders the same merged
 * definitions the server charges against.</p>
 *
 * <p>Registration happens on {@link AddReloadListenerEvent} (forge bus).
 * The test seam {@link #installOverlaysForTests} mirrors
 * {@link AbilityRegistries#installRegistryForTests}.</p>
 ^/
@Mod.EventBusSubscriber(modid = AbilityCore.MOD_ID)
public final class DefinitionOverlays {

    /^* The file name inside {@code data/<ns>/data_maps/ability_core/abilities/}. ^/
    private static final String FILE_NAME = "definition_overlay";

    /^* The folder inside a datapack's {@code data/<ns>/} (neoforge's path). ^/
    private static final String FOLDER = "data_maps/ability_core/abilities";

    private static final Logger LOGGER = LogUtils.getLogger();

    /^*
     * The live map: server - installed by the reload listener; client - the
     * login/reload push (identical content in singleplayer, where both run
     * in one JVM).
     ^/
    private static volatile Map<ResourceLocation, DefinitionOverlay> overlays = Map.of();

    @Nullable
    private static volatile Map<ResourceLocation, DefinitionOverlay> testOverlays;

    private DefinitionOverlays() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SimpleJsonResourceReloadListener(new Gson(), FOLDER) {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> files,
                    ResourceManager resourceManager, ProfilerFiller profiler) {
                install(files);
                syncToPlayers();
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NetworkRegistration.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new DefinitionOverlaySync(overlays));
        }
    }

    /^*
     * The reload body: every file named {@code definition_overlay}
     * contributes its values (later files win on conflicts); a file that
     * does not parse logs and is skipped - the reload never fails.
     *
     * @param files vanilla-keyed files from scanDirectory with their JSON
     ^/
    static void install(Map<ResourceLocation, JsonElement> files) {
        Map<ResourceLocation, DefinitionOverlay> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            if (!FILE_NAME.equals(entry.getKey().getPath())) {
                continue;
            }
            try {
                mergeValues(entry.getValue(), loaded);
            } catch (RuntimeException e) {
                LOGGER.error("Definition overlay file {} is invalid - ignored: {}",
                        entry.getKey(), e.getMessage());
            }
        }
        overlays = Map.copyOf(loaded);
    }

    /^*
     * Parses one file into the accumulating map. NeoForge's data-map file is
     * a {@code DataMapFile} record ({@code replace}/{@code values}/
     * {@code removals}); a bare id-to-overlay object parses too, so both
     * shapes a datapack may carry load. {@code removals} are an
     * advanced-type feature this overlay never used - ignored with a debug
     * line when present.
     ^/
    private static void mergeValues(JsonElement file,
            Map<ResourceLocation, DefinitionOverlay> into) {
        JsonObject object = file.getAsJsonObject();
        JsonElement values = object.has("values") ? object.get("values") : file;
        if (!values.isJsonObject()) {
            throw new IllegalArgumentException("overlay file must be an object (or carry 'values')");
        }
        if (object.has("removals") && !object.get("removals").isJsonNull()) {
            LOGGER.debug("definition overlay removals are neoforge-only - ignored here");
        }
        for (Map.Entry<String, JsonElement> overlay : values.getAsJsonObject().entrySet()) {
            DefinitionOverlay parsed = DefinitionOverlay.CODEC
                    .parse(JsonOps.INSTANCE, overlay.getValue())
                    .resultOrPartial(error -> LOGGER.error(
                            "Definition overlay for '{}' is invalid - skipped: {}",
                            overlay.getKey(), error))
                    .orElse(null);
            if (parsed != null) {
                into.put(new ResourceLocation(overlay.getKey()), parsed);
            }
        }
    }

    /^* Pushes the fresh map to every connected player (after a reload). ^/
    private static void syncToPlayers() {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return; // no live server (unit-test reload): nothing to push
        }
        DefinitionOverlaySync payload = new DefinitionOverlaySync(overlays);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NetworkRegistration.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }

    /^*
     * The overlay attached to this id, or null. Live read (never cached):
     * a datapack {@code /reload} changes the answer on the next lookup.
     ^/
    @Nullable
    public static DefinitionOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, DefinitionOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        return overlays.get(abilityId);
    }

    /^*
     * Client-side: install the server's pushed map (login and reload sync;
     * the singleplayer client overwrites with identical content).
     ^/
    public static void installSynced(Map<ResourceLocation, DefinitionOverlay> synced) {
        overlays = Map.copyOf(synced);
    }

    /^*
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link AbilityRegistries#installRegistryForTests}); always reset in
     * teardown.
     ^/
    public static void installOverlaysForTests(@Nullable Map<ResourceLocation, DefinitionOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.registry;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.bitwisemadness.abilitycore.sync.DefinitionOverlaySync;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/^*
 * Datapack definition overlays on the ability carrier (issue #12's
 * data-map sub-part) - the fabric twin of the forge reload listener: the
 * SAME datapack file NeoForge's DataMapLoader scans
 * ({@code data/<ns>/data_maps/ability_core/abilities/definition_overlay.json})
 * loads through a reload listener and lives in a map here - fabric has no
 * registry data maps. Lookups stay <b>live</b>: a datapack {@code /reload}
 * installs fresh values for the next lookup - one map swap, no per-read
 * cache.
 *
 * <p>The push rides this line too (the fabric network surface, phase 2t):
 * the forge arm's login/reload sends spelled through fabric-api - the map
 * goes to each client on join ({@code ServerPlayConnectionEvents.JOIN})
 * and after every datapack reload, over {@link DefinitionOverlaySync} -
 * so the menu renders the same merged definitions the server charges
 * against. The live server is tracked through the lifecycle events (the
 * forge arm's {@code ServerLifecycleHooks} has no fabric equivalent).
 * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#definition}
 * merges whatever is installed here at lookup, exactly like the spec
 * loaders merge their data-map values.</p>
 *
 * <p>Registration happens in the fabric entrypoint ({@link #register()},
 * the ResourceManagerHelper reload-listener shape). The test seam
 * {@link #installOverlaysForTests} mirrors
 * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests}.</p>
 ^/
public final class DefinitionOverlays {

    /^* The file name inside {@code data/<ns>/data_maps/ability_core/abilities/}. ^/
    private static final String FILE_NAME = "definition_overlay";

    /^* The folder inside a datapack's {@code data/<ns>/} (neoforge's path). ^/
    private static final String FOLDER = "data_maps/ability_core/abilities";

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* The live map, installed by the reload listener (server-side only). ^/
    private static volatile Map<ResourceLocation, DefinitionOverlay> overlays = Map.of();

    @Nullable
    private static volatile Map<ResourceLocation, DefinitionOverlay> testOverlays;

    private DefinitionOverlays() {
    }

    /^* Called from the fabric entrypoint at init: registers the listeners. ^/
    public static void register() {
        ResourceManagerHelper.get(PackType.SERVER_DATA)
                .registerReloadListener(new Listener());
        // The live server, tracked for the post-reload push - the forge
        // arm's ServerLifecycleHooks.getCurrentServer shape
        ServerLifecycleEvents.SERVER_STARTED.register(server -> currentServer = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
        // The login push: the same moment the forge arm's PlayerLoggedInEvent fires
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                sender.sendPacket(new DefinitionOverlaySync(overlays)));
    }

    /^* The server-data reload listener, carrying the fabric identity. ^/
    private static final class Listener
            extends SimpleJsonResourceReloadListener
            implements IdentifiableResourceReloadListener {

        private static final ResourceLocation ID =
                ResourceLocation.fromNamespaceAndPath("ability_core", "definition_overlays");

        Listener() {
            super(new Gson(), FOLDER);
        }

        @Override
        public ResourceLocation getFabricId() {
            return ID;
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files,
                ResourceManager resourceManager, ProfilerFiller profiler) {
            install(files);
            syncToPlayers();
        }
    }

    /^*
     * The reload body: every file named {@code definition_overlay}
     * contributes its values (later files win on conflicts); a file that
     * does not parse logs and is skipped - the reload never fails.
     *
     * @param files vanilla-keyed files from scanDirectory with their JSON
     ^/
    static void install(Map<ResourceLocation, JsonElement> files) {
        Map<ResourceLocation, DefinitionOverlay> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            if (!FILE_NAME.equals(entry.getKey().getPath())) {
                continue;
            }
            try {
                mergeValues(entry.getValue(), loaded);
            } catch (RuntimeException e) {
                LOGGER.error("Definition overlay file {} is invalid - ignored: {}",
                        entry.getKey(), e.getMessage());
            }
        }
        overlays = Map.copyOf(loaded);
    }

    /^*
     * Parses one file into the accumulating map. NeoForge's data-map file is
     * a {@code DataMapFile} record ({@code replace}/{@code values}/
     * {@code removals}); a bare id-to-overlay object parses too, so both
     * shapes a datapack may carry load. {@code removals} are an
     * advanced-type feature this overlay never used - ignored with a debug
     * line when present.
     ^/
    private static void mergeValues(JsonElement file,
            Map<ResourceLocation, DefinitionOverlay> into) {
        JsonObject object = file.getAsJsonObject();
        JsonElement values = object.has("values") ? object.get("values") : file;
        if (!values.isJsonObject()) {
            throw new IllegalArgumentException("overlay file must be an object (or carry 'values')");
        }
        if (object.has("removals") && !object.get("removals").isJsonNull()) {
            LOGGER.debug("definition overlay removals are neoforge-only - ignored here");
        }
        for (Map.Entry<String, JsonElement> overlay : values.getAsJsonObject().entrySet()) {
            DefinitionOverlay parsed = DefinitionOverlay.CODEC
                    .parse(JsonOps.INSTANCE, overlay.getValue())
                    .resultOrPartial(error -> LOGGER.error(
                            "Definition overlay for '{}' is invalid - skipped: {}",
                            overlay.getKey(), error))
                    .orElse(null);
            if (parsed != null) {
                // 1.21 removed the single-arg constructor; parse is the
                // replacement (the forge arm's copy predates it).
                into.put(ResourceLocation.parse(overlay.getKey()), parsed);
            }
        }
    }

    /^*
     * The overlay attached to this id, or null. Live read (never cached):
     * a datapack {@code /reload} changes the answer on the next lookup.
     ^/
    @Nullable
    public static DefinitionOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, DefinitionOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        return overlays.get(abilityId);
    }

    /^*
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests}); always reset in
     * teardown.
     ^/
    public static void installOverlaysForTests(@Nullable Map<ResourceLocation, DefinitionOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }

    /^*
     * The live server, tracked for the post-reload push - null when no
     * server is running (the unit-test reload: nothing to push).
     ^/
    @Nullable
    private static volatile MinecraftServer currentServer;

    /^* Pushes the fresh map to every connected player (after a reload). ^/
    private static void syncToPlayers() {
        MinecraftServer server = currentServer;
        if (server == null) {
            return; // no live server (unit-test reload): nothing to push
        }
        DefinitionOverlaySync payload = new DefinitionOverlaySync(overlays);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    /^*
     * Client-side: install the server's pushed map (login and reload sync;
     * the singleplayer client overwrites with identical content).
     ^/
    public static void installSynced(Map<ResourceLocation, DefinitionOverlay> synced) {
        overlays = Map.copyOf(synced);
    }
}

*/
//?}
