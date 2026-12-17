//? if neoforge {
package org.bitwisemadness.abilitycore.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * The core-owned ability registry (REQ-CORE-01, ADR-001).
 *
 * <p>A built-in NeoForge registry: entries are registered <em>in code</em> by
 * providers on their own mod buses through the standard
 * {@code RegisterEvent} for {@link #ABILITY_REGISTRY_KEY}. Datapack extension
 * of entry data is served separately via data maps (ADR-001), not by making
 * this registry datapack-backed.</p>
 *
 * <p>Registration semantics: duplicate ids are rejected loudly by vanilla
 * {@code Registry.register}; malformed definitions are rejected by the
 * {@code onAdd} validation callback, which also runs when the registry is
 * rebuilt from a server sync - both sides validate identically.</p>
 *
 * <p>Sync semantics (verified against NeoForge 1.21.1 source): {@code sync(true)}
 * synchronises <em>numerical ids and the entry set</em> to clients via
 * {@code RegistrySnapshot} (id-to-key maps only - entry <em>content</em> is
 * never sent by the platform). Client-known definition content therefore rides
 * explicit payloads (REQ-CORE-08 catalog payload; recorded on core#19).</p>
 *
 * <p>The live registry is exposed through {@link #registry()} rather than a
 * public field: null-until-loaded semantics stay identical, and the field is
 * not externally mutable (keeps the SpotBugs baseline at zero findings).</p>
 */
public final class AbilityRegistries {

    /** Registry key providers register against on their own mod bus. */
    public static final ResourceKey<Registry<AbilityDefinition>> ABILITY_REGISTRY_KEY =
            ResourceKey.createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath(AbilityCore.MOD_ID, "abilities"));

    private static Registry<AbilityDefinition> registry;

    private AbilityRegistries() {
    }

    /**
     * The live registry, or null until mod loading constructs it (never null
     * once the game reaches gameplay state - GameTest-asserted).
     */
    @Nullable
    public static Registry<AbilityDefinition> registry() {
        return registry;
    }

    /**
     * The definition for this id <b>with any datapack overlay merged at
     * lookup</b> (issue #12), or null when the id is absent or the registry
     * does not exist yet. Every definition read in core goes through here so
     * display, validation and charging all see the same overlaid values;
     * lookups are live, so a datapack {@code /reload} applies immediately.
     */
    @Nullable
    public static AbilityDefinition definition(ResourceLocation abilityId) {
        Registry<AbilityDefinition> current = registry;
        if (current == null) {
            return null;
        }
        AbilityDefinition base = current.get(abilityId);
        if (base == null) {
            return null;
        }
        DefinitionOverlay overlay = DefinitionOverlays.get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /** False until {@link #onNewRegistry} ran (login-window placeholder rule). */
    public static boolean isReady() {
        return registry != null;
    }

    /** Mod-bus listener: creates and registers the registry (both sides). */
    public static void onNewRegistry(NewRegistryEvent event) {
        registry = event.create(new RegistryBuilder<>(ABILITY_REGISTRY_KEY)
                .sync(true)
                .onAdd(AbilityRegistries::validateEntry));
    }

    /**
     * Test-support: installs an isolated fixture registry (unit tests cannot
     * boot FML). Production code must never call this - use the real registry
     * from {@link #registry()}.
     */
    @ApiStatus.Internal
    public static void installRegistryForTests(@Nullable Registry<AbilityDefinition> fixture) {
        registry = fixture;
    }

    private static void validateEntry(Registry<AbilityDefinition> registry, int id,
            ResourceKey<AbilityDefinition> key, AbilityDefinition value) {
        value.validateOrThrow(key.location());
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistryInternal;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryManager;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/^*
 * The core-owned ability registry (REQ-CORE-01, ADR-001).
 *
 * <p>A built-in forge registry: entries are registered <em>in code</em> by
 * providers on their own mod buses through the standard
 * {@link RegisterEvent} for {@link #ABILITY_REGISTRY_KEY}. Datapack extension
 * of entry data is served separately via the overlay files (ADR-001), not by
 * making this registry datapack-backed.</p>
 *
 * <p>Forge's registry system is {@code IForgeRegistry}-first:
 * {@link NewRegistryEvent} creates the forge-side registry (its add callback
 * owns the validation below), and the vanilla {@link Registry} view - the
 * instance every read in this codebase goes through - arrives with the same
 * key's {@link RegisterEvent}: forge injects that registry's wrapper
 * (a {@code MappedRegistry}) into the root registry, so the lookup never
 * misses. The field therefore fills at RegisterEvent time instead of
 * NewRegistryEvent time; both land before any gameplay read, and
 * {@link #isReady()} keeps its false-until-loaded contract. The builder
 * opts into {@code hasTags()} because that wrapper is what makes the vanilla
 * view exist (tags ride along unused), and into {@code disableSaving()}
 * because neoforge's builder has no world-disc persistence to match.</p>
 *
 * <p>Registration semantics: duplicate ids are rejected loudly by the
 * registry; malformed definitions are rejected by the {@code onAdd}
 * validation callback, which also runs when an entry is registered - both
 * sides validate identically.</p>
 *
 * <p>The live registry is exposed through {@link #registry()} rather than a
 * public field: null-until-loaded semantics stay identical, and the field
 * is not externally mutable (keeps the SpotBugs baseline at zero findings).</p>
 ^/
public final class AbilityRegistries {

    /^* Registry key providers register against on their own mod bus. ^/
    public static final ResourceKey<Registry<AbilityDefinition>> ABILITY_REGISTRY_KEY =
            ResourceKey.createRegistryKey(
                    new ResourceLocation(AbilityCore.MOD_ID, "abilities"));

    private static Registry<AbilityDefinition> registry;

    private AbilityRegistries() {
    }

    /^*
     * The live registry, or null until mod loading constructs it (never null
     * once the game reaches gameplay state - GameTest-asserted).
     ^/
    @Nullable
    public static Registry<AbilityDefinition> registry() {
        return registry;
    }

    /^*
     * The definition for this id <b>with any datapack overlay merged at
     * lookup</b> (issue #12), or null when the id is absent or the registry
     * does not exist yet. Every definition read in core goes through here so
     * display, validation and charging all see the same overlaid values;
     * lookups are live, so a datapack {@code /reload} applies immediately.
     ^/
    @Nullable
    public static AbilityDefinition definition(ResourceLocation abilityId) {
        Registry<AbilityDefinition> current = registry;
        if (current == null) {
            return null;
        }
        AbilityDefinition base = current.get(abilityId);
        if (base == null) {
            return null;
        }
        DefinitionOverlay overlay = DefinitionOverlays.get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /^* False until the RegisterEvent wiring ran (login-window placeholder rule). ^/
    public static boolean isReady() {
        return registry != null;
    }

    /^* Mod-bus listener: creates the forge-side registry (validation is its add callback). ^/
    public static void onNewRegistry(NewRegistryEvent event) {
        event.create(new RegistryBuilder<AbilityDefinition>()
                .setName(ABILITY_REGISTRY_KEY.location())
                // The vanilla view every read goes through is the registry's
                // wrapper, and only the tag opt-in creates one (tags ride along
                // unused - ability tags are definition fields, never registry tags).
                .hasTags()
                // Neoforge's builder has no world-disc persistence at all;
                // forge's default would add it, so opt out for parity.
                .disableSaving()
                .onAdd(AbilityRegistries::validateEntry));
    }

    /^* Mod-bus listener: captures this key's vanilla registry view. ^/
    public static void onRegister(RegisterEvent event) {
        if (ABILITY_REGISTRY_KEY.equals(event.getRegistryKey())) {
            Registry<AbilityDefinition> vanilla = event.getVanillaRegistry();
            if (vanilla != null) {
                registry = vanilla;
            }
        }
    }

    /^*
     * Test-support: installs an isolated fixture registry (unit tests cannot
     * boot FML). Production code must never call this - use the real registry
     * from {@link #registry()}.
     ^/
    @ApiStatus.Internal
    public static void installRegistryForTests(@Nullable Registry<AbilityDefinition> fixture) {
        registry = fixture;
    }

    private static void validateEntry(IForgeRegistryInternal<AbilityDefinition> owner,
            RegistryManager stage, int id, ResourceKey<AbilityDefinition> key,
            AbilityDefinition value, @Nullable AbilityDefinition old) {
        value.validateOrThrow(key.location());
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.registry;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/^*
 * The fabric carrier of the core-owned ability registry (REQ-CORE-01,
 * ADR-001) - the static-map twin of the spec loaders' built-in registry.
 *
 * <p>Fabric has no mod-bus registry event for custom registries, and every
 * fabric-live consumer reads by id or iterates the id set - so the honest
 * carrier is a static volatile id-to-definition map, not a platform
 * registry: providers register in code through {@link
 * #register(ResourceLocation, AbilityDefinition)} at their own init (the
 * seam the spec loaders' {@code RegisterEvent} wiring plays), and the
 * entrypoint installs the empty carrier at mod init - the
 * null-until-loaded window matches NewRegistryEvent's timing, so
 * {@link #isReady()} keeps its placeholder contract.</p>
 *
 * <p>Registration semantics: duplicate ids are rejected loudly (vanilla's
 * duplicate rule), and malformed definitions are rejected by the same
 * {@code validateOrThrow} the spec loaders' {@code onAdd} callback runs -
 * both sides validate identically.</p>
 *
 * <p>No client sync: the spec loaders sync the id map through the
 * platform's registry snapshot; fabric's sync surface is a later phase,
 * and every fabric-live read today is server-side. Client-known
 * definition content rides explicit payloads there (REQ-CORE-08,
 * recorded on core#19) - unchanged here.</p>
 *
 * <p>The live carrier is exposed through {@link #registry()} as an
 * unmodifiable view rather than a public field: null-until-loaded
 * semantics stay identical, and the field is not externally mutable.</p>
 ^/
public final class AbilityRegistries {

    private static volatile Map<ResourceLocation, AbilityDefinition> registry;

    private AbilityRegistries() {
    }

    /^*
     * Entrypoint wiring: installs the empty carrier, idempotently. From
     * here on absent ids answer the registry's own missing-entry
     * semantics, not the pre-load window - and providers may register.
     ^/
    public static void register() {
        if (registry == null) {
            registry = Map.of();
        }
    }

    /^*
     * The provider seam: registers one definition - call from the
     * provider's own init, fabric has no registry event to listen on.
     * Installs the carrier on first use; duplicate ids are rejected
     * loudly; malformed definitions are validated exactly as the spec
     * loaders validate on add.
     *
     * @param abilityId the id the definition registers under
     * @param definition the provider's definition
     ^/
    public static void register(ResourceLocation abilityId, AbilityDefinition definition) {
        Objects.requireNonNull(abilityId, "abilityId");
        Objects.requireNonNull(definition, "definition");
        Map<ResourceLocation, AbilityDefinition> current = registry;
        Map<ResourceLocation, AbilityDefinition> base = current == null ? Map.of() : current;
        if (base.containsKey(abilityId)) {
            throw new IllegalStateException("Duplicate ability id registered: " + abilityId);
        }
        definition.validateOrThrow(abilityId);
        Map<ResourceLocation, AbilityDefinition> next = new HashMap<>(base);
        next.put(abilityId, definition);
        registry = Map.copyOf(next);
    }

    /^*
     * The live carrier, or null until the entrypoint (or the first
     * registration) installed it - never null once the game reaches
     * gameplay state - as an unmodifiable map view. The map shape keeps
     * every read-side call site (containsKey/keySet/get) identical to
     * the spec loaders' registry reads.
     ^/
    @Nullable
    public static Map<ResourceLocation, AbilityDefinition> registry() {
        Map<ResourceLocation, AbilityDefinition> current = registry;
        return current == null ? null : Collections.unmodifiableMap(current);
    }

    /^*
     * The definition for this id <b>with any datapack overlay merged at
     * lookup</b> (issue #12), or null when the id is absent or the
     * carrier is not installed yet. Every definition read in core goes
     * through here so display, validation and charging all see the same
     * overlaid values; lookups are live, so a datapack {@code /reload}
     * applies immediately.
     ^/
    @Nullable
    public static AbilityDefinition definition(ResourceLocation abilityId) {
        Map<ResourceLocation, AbilityDefinition> current = registry;
        if (current == null) {
            return null;
        }
        AbilityDefinition base = current.get(abilityId);
        if (base == null) {
            return null;
        }
        DefinitionOverlay overlay = DefinitionOverlays.get(abilityId);
        return overlay != null ? overlay.mergeInto(base) : base;
    }

    /^* False until the carrier was installed (login-window placeholder rule). ^/
    public static boolean isReady() {
        return registry != null;
    }

    /^*
     * Test-support: installs an isolated fixture carrier (unit tests
     * cannot boot a loader). Production code must never call this - use
     * the live carrier from {@link #registry()}.
     *
     * @param fixture the map to serve, or null to reset to the
     *                pre-install window
     ^/
    @ApiStatus.Internal
    public static void installRegistryForTests(
            @Nullable Map<ResourceLocation, AbilityDefinition> fixture) {
        registry = fixture == null ? null : Map.copyOf(fixture);
    }
}

*/
//?}
