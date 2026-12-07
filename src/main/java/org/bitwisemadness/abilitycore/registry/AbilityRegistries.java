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
//?}
