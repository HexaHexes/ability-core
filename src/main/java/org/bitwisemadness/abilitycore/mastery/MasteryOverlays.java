//? if neoforge {
package org.bitwisemadness.abilitycore.mastery;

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
import org.bitwisemadness.abilitycore.api.MasteryDeclarations;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.bitwisemadness.abilitycore.registry.AbilityRegistries;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Datapack mastery-spec overlays on the built-in ability registry
 * (REQ-CORE-12) - the data-map twin of {@code DefinitionOverlays}: JSON at
 * {@code data/<ns>/data_maps/ability_core/mastery_spec/<name>.json}, live
 * reads (NeoForge refills the store on datapack {@code /reload}), no
 * listener, no cache.
 *
 * <p>Not synced to clients: awards, effect reads and the query answer all
 * run server-side, and display rides the explicit mastery query payload
 * (REQ-CORE-12's contract) - so the overlay never needs to exist on a
 * client.</p>
 *
 * <p><b>Opt-in stays single-sourced</b>: an overlay only ever tunes a
 * spec that code declared ({@link MasteryDeclarations}); an id without a
 * declaration has no system at all, overlay or not. The test seam
 * {@link #installOverlaysForTests} mirrors
 * {@link AbilityRegistries#installRegistryForTests}.</p>
 */
@EventBusSubscriber(modid = AbilityCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class MasteryOverlays {

    /** {@code data/<ns>/data_maps/ability_core/mastery_spec/<name>.json} */
    public static final ResourceLocation TYPE_ID =
            ResourceLocation.fromNamespaceAndPath(AbilityCore.MOD_ID, "mastery_spec");

    /** Per-id spec overlays, server-side only (never synced). */
    public static final DataMapType<AbilityDefinition, MasterySpecOverlay> TYPE =
            DataMapType.builder(TYPE_ID, AbilityRegistries.ABILITY_REGISTRY_KEY,
                    MasterySpecOverlay.CODEC).build();

    @Nullable
    private static volatile Map<ResourceLocation, MasterySpecOverlay> testOverlays;

    private MasteryOverlays() {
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
    public static MasterySpecOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, MasterySpecOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        Registry<AbilityDefinition> registry = AbilityRegistries.registry();
        if (registry == null) {
            return null;
        }
        return registry.getData(TYPE,
                ResourceKey.create(AbilityRegistries.ABILITY_REGISTRY_KEY, abilityId));
    }

    /**
     * The spec every award/effect read uses: the code declaration with
     * any datapack overlay merged at lookup, or null when the id declared
     * nothing (the opt-out answer - an overlay alone never opts an id in).
     * Live: a {@code /reload} applies on the next read.
     *
     * @param abilityId the declared ability
     * @return the merged spec, or null when undeclared
     */
    @Nullable
    public static MasterySpec specFor(ResourceLocation abilityId) {
        MasterySpec base = MasteryDeclarations.get(abilityId).orElse(null);
        if (base == null) {
            return null;
        }
        MasterySpecOverlay overlay = get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /**
     * The default exclusion (owner's brief): an ability with no valid
     * axis behaves exactly as blacklisted - no awards, no share landing,
     * no query entry. Reads the overlay-merged spec, so an axis a
     * datapack overlay adds counts; an undeclared id answers false (it
     * never declared one either).
     *
     * @param abilityId the ability to test
     * @return true when the merged spec declares at least one effect axis
     */
    public static boolean hasValidAxis(ResourceLocation abilityId) {
        MasterySpec spec = specFor(abilityId);
        return spec != null && !spec.effects().isEmpty();
    }

    /**
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link AbilityRegistries#installRegistryForTests}); always reset in
     * teardown.
     */
    @ApiStatus.Internal
    public static void installOverlaysForTests(
            @Nullable Map<ResourceLocation, MasterySpecOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.mastery;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.api.MasteryDeclarations;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/^*
 * Datapack mastery-spec overlays on the built-in ability registry
 * (REQ-CORE-12) - the twin of {@code DefinitionOverlays}: JSON at
 * {@code data/<ns>/data_maps/ability_core/mastery_spec.json} (the path
 * NeoForge's DataMapLoader scans for this type), loaded through a reload
 * listener on this line - forge 1.20.1 has no registry data maps - and
 * read live: a datapack {@code /reload} installs fresh values for the next
 * lookup, no per-read cache.
 *
 * <p>Not synced to clients: awards, effect reads and the query answer all
 * run server-side, and display rides the explicit mastery query payload
 * (REQ-CORE-12's contract) - so the overlay never needs to exist on a
 * client.</p>
 *
 * <p><b>Opt-in stays single-sourced</b>: an overlay only ever tunes a
 * spec that code declared ({@link MasteryDeclarations}); an id without a
 * declaration has no system at all, overlay or not. The test seam
 * {@link #installOverlaysForTests} mirrors
 * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests}.</p>
 ^/
@Mod.EventBusSubscriber(modid = AbilityCore.MOD_ID)
public final class MasteryOverlays {

    /^* The file name inside {@code data/<ns>/data_maps/ability_core/abilities/}. ^/
    private static final String FILE_NAME = "mastery_spec";

    /^* The folder inside a datapack's {@code data/<ns>/} (neoforge's path). ^/
    private static final String FOLDER = "data_maps/ability_core/abilities";

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* The live map, installed by the reload listener (server-side only). ^/
    private static volatile Map<ResourceLocation, MasterySpecOverlay> overlays = Map.of();

    @Nullable
    private static volatile Map<ResourceLocation, MasterySpecOverlay> testOverlays;

    private MasteryOverlays() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SimpleJsonResourceReloadListener(new Gson(), FOLDER) {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> files,
                    ResourceManager resourceManager, ProfilerFiller profiler) {
                install(files);
            }
        });
    }

    /^*
     * The reload body: every file named {@code mastery_spec} contributes
     * its values (later files win on conflicts); a file that does not
     * parse logs and is skipped - the reload never fails.
     *
     * @param files vanilla-keyed files from scanDirectory with their JSON
     ^/
    static void install(Map<ResourceLocation, JsonElement> files) {
        Map<ResourceLocation, MasterySpecOverlay> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            if (!FILE_NAME.equals(entry.getKey().getPath())) {
                continue;
            }
            try {
                mergeValues(entry.getValue(), loaded);
            } catch (RuntimeException e) {
                LOGGER.error("Mastery spec overlay file {} is invalid - ignored: {}",
                        entry.getKey(), e.getMessage());
            }
        }
        overlays = Map.copyOf(loaded);
    }

    /^*
     * Parses one file into the accumulating map - the {@code DataMapFile}
     * record shape NeoForge writes ({@code replace}/{@code values}/
     * {@code removals}) with a bare id-to-overlay object accepted too (see
     * {@code DefinitionOverlays}).
     ^/
    private static void mergeValues(JsonElement file,
            Map<ResourceLocation, MasterySpecOverlay> into) {
        JsonElement values = file.getAsJsonObject().has("values")
                ? file.getAsJsonObject().get("values")
                : file;
        if (!values.isJsonObject()) {
            throw new IllegalArgumentException("overlay file must be an object (or carry 'values')");
        }
        for (Map.Entry<String, JsonElement> overlay : values.getAsJsonObject().entrySet()) {
            MasterySpecOverlay parsed = MasterySpecOverlay.CODEC
                    .parse(JsonOps.INSTANCE, overlay.getValue())
                    .resultOrPartial(error -> LOGGER.error(
                            "Mastery spec overlay for '{}' is invalid - skipped: {}",
                            overlay.getKey(), error))
                    .orElse(null);
            if (parsed != null) {
                into.put(new ResourceLocation(overlay.getKey()), parsed);
            }
        }
    }

    /^*
     * The overlay attached to this id, or null. Live read (never cached):
     * a datapack {@code /reload} changes the answer on the next lookup.
     ^/
    @Nullable
    public static MasterySpecOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, MasterySpecOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        return overlays.get(abilityId);
    }

    /^*
     * The spec every award/effect read uses: the code declaration with
     * any datapack overlay merged at lookup, or null when the id declared
     * nothing (the opt-out answer - an overlay alone never opts an id in).
     * Live: a {@code /reload} applies on the next read.
     *
     * @param abilityId the declared ability
     * @return the merged spec, or null when undeclared
     ^/
    @Nullable
    public static MasterySpec specFor(ResourceLocation abilityId) {
        MasterySpec base = MasteryDeclarations.get(abilityId).orElse(null);
        if (base == null) {
            return null;
        }
        MasterySpecOverlay overlay = get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /^*
     * The default exclusion (owner's brief): an ability with no valid
     * axis behaves exactly as blacklisted - no awards, no share landing,
     * no query entry. Reads the overlay-merged spec, so an axis a
     * datapack overlay adds counts; an undeclared id answers false (it
     * never declared one either).
     *
     * @param abilityId the ability to test
     * @return true when the merged spec declares at least one effect axis
     ^/
    public static boolean hasValidAxis(ResourceLocation abilityId) {
        MasterySpec spec = specFor(abilityId);
        return spec != null && !spec.effects().isEmpty();
    }

    /^*
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests});
     * always reset in teardown.
     ^/
    @ApiStatus.Internal
    public static void installOverlaysForTests(
            @Nullable Map<ResourceLocation, MasterySpecOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.mastery;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import org.bitwisemadness.abilitycore.api.MasteryDeclarations;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/^*
 * Datapack mastery-spec overlays on the built-in ability registry
 * (REQ-CORE-12) - the twin of {@code DefinitionOverlays}: JSON at
 * {@code data/<ns>/data_maps/ability_core/abilities/mastery_spec.json}
 * (the path NeoForge's DataMapLoader scans for this type, kept so packs
 * stay cross-loader), loaded through a reload listener on this line -
 * fabric has no registry data maps - and read live: a datapack
 * {@code /reload} installs fresh values for the next lookup, no per-read
 * cache.
 *
 * <p>Not synced to clients: awards, effect reads and the query answer all
 * run server-side, and display rides the explicit mastery query payload
 * (REQ-CORE-12's contract) - so the overlay never needs to exist on a
 * client.</p>
 *
 * <p><b>Opt-in stays single-sourced</b>: an overlay only ever tunes a
 * spec that code declared ({@link MasteryDeclarations}); an id without a
 * declaration has no system at all, overlay or not. The test seam
 * {@link #installOverlaysForTests} mirrors
 * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests}.</p>
 ^/
public final class MasteryOverlays {

    /^* The file name inside {@code data/<ns>/data_maps/ability_core/abilities/}. ^/
    private static final String FILE_NAME = "mastery_spec";

    /^* The folder inside a datapack's {@code data/<ns>/} (neoforge's path). ^/
    private static final String FOLDER = "data_maps/ability_core/abilities";

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* The live map, installed by the reload listener (server-side only). ^/
    private static volatile Map<ResourceLocation, MasterySpecOverlay> overlays = Map.of();

    @Nullable
    private static volatile Map<ResourceLocation, MasterySpecOverlay> testOverlays;

    private MasteryOverlays() {
    }

    /^* Called from the fabric entrypoint at init: registers the reload listener. ^/
    public static void register() {
        ResourceManagerHelper.get(PackType.SERVER_DATA)
                .registerReloadListener(new Listener());
    }

    /^* The server-data reload listener, carrying the fabric identity. ^/
    private static final class Listener
            extends SimpleJsonResourceReloadListener
            implements IdentifiableResourceReloadListener {

        private static final ResourceLocation ID =
                ResourceLocation.fromNamespaceAndPath("ability_core", "mastery_overlays");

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
        }
    }

    /^*
     * The reload body: every file named {@code mastery_spec} contributes
     * its values (later files win on conflicts); a file that does not
     * parse logs and is skipped - the reload never fails.
     *
     * @param files vanilla-keyed files from scanDirectory with their JSON
     ^/
    static void install(Map<ResourceLocation, JsonElement> files) {
        Map<ResourceLocation, MasterySpecOverlay> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            if (!FILE_NAME.equals(entry.getKey().getPath())) {
                continue;
            }
            try {
                mergeValues(entry.getValue(), loaded);
            } catch (RuntimeException e) {
                LOGGER.error("Mastery spec overlay file {} is invalid - ignored: {}",
                        entry.getKey(), e.getMessage());
            }
        }
        overlays = Map.copyOf(loaded);
    }

    /^*
     * Parses one file into the accumulating map - the {@code DataMapFile}
     * record shape NeoForge writes ({@code replace}/{@code values}/
     * {@code removals}) with a bare id-to-overlay object accepted too (see
     * {@code DefinitionOverlays}).
     ^/
    private static void mergeValues(JsonElement file,
            Map<ResourceLocation, MasterySpecOverlay> into) {
        JsonElement values = file.getAsJsonObject().has("values")
                ? file.getAsJsonObject().get("values")
                : file;
        if (!values.isJsonObject()) {
            throw new IllegalArgumentException("overlay file must be an object (or carry 'values')");
        }
        for (Map.Entry<String, JsonElement> overlay : values.getAsJsonObject().entrySet()) {
            MasterySpecOverlay parsed = MasterySpecOverlay.CODEC
                    .parse(JsonOps.INSTANCE, overlay.getValue())
                    .resultOrPartial(error -> LOGGER.error(
                            "Mastery spec overlay for '{}' is invalid - skipped: {}",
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
    public static MasterySpecOverlay get(ResourceLocation abilityId) {
        Map<ResourceLocation, MasterySpecOverlay> installed = testOverlays;
        if (installed != null) {
            return installed.get(abilityId);
        }
        return overlays.get(abilityId);
    }

    /^*
     * The spec every award/effect read uses: the code declaration with
     * any datapack overlay merged at lookup, or null when the id declared
     * nothing (the opt-out answer - an overlay alone never opts an id in).
     * Live: a {@code /reload} applies on the next read.
     *
     * @param abilityId the declared ability
     * @return the merged spec, or null when undeclared
     ^/
    @Nullable
    public static MasterySpec specFor(ResourceLocation abilityId) {
        MasterySpec base = MasteryDeclarations.get(abilityId).orElse(null);
        if (base == null) {
            return null;
        }
        MasterySpecOverlay overlay = get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /^*
     * The default exclusion (owner's brief): an ability with no valid
     * axis behaves exactly as blacklisted - no awards, no share landing,
     * no query entry. Reads the overlay-merged spec, so an axis a
     * datapack overlay adds counts; an undeclared id answers false (it
     * never declared one either).
     *
     * @param abilityId the ability to test
     * @return true when the merged spec declares at least one effect axis
     ^/
    public static boolean hasValidAxis(ResourceLocation abilityId) {
        MasterySpec spec = specFor(abilityId);
        return spec != null && !spec.effects().isEmpty();
    }

    /^*
     * Test-support: swaps the overlay source wholesale (mirrors
     * {@link org.bitwisemadness.abilitycore.registry.AbilityRegistries#installRegistryForTests}); always reset in
     * teardown.
     ^/
    @ApiStatus.Internal
    public static void installOverlaysForTests(
            @Nullable Map<ResourceLocation, MasterySpecOverlay> overlays) {
        testOverlays = overlays == null ? null : Map.copyOf(overlays);
    }
}
*/
//?}
