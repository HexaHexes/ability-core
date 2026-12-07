//? if 1.21.1 {
package org.bitwisemadness.abilitycore.registry;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.bitwisemadness.abilitycore.api.ActivationType;
import org.bitwisemadness.abilitycore.api.ResourceCost;
import org.bitwisemadness.abilitycore.api.Stat;
import org.jetbrains.annotations.Nullable;

/**
 * A datapack's per-id definition overlay (issue #12's data-map sub-part,
 * REQ-BW-07's datapack override path). Every field mirrors
 * {@link AbilityDefinition}'s JSON shape and is optional: a present value
 * replaces the code-registered base at lookup, an absent one keeps it, and
 * {@code data} merges per-key (overlay wins conflicts, base keys are kept).
 * {@code tags} replaces wholesale when present.
 *
 * <p>The JSON here is the public contract (see {@code docs/datapack-overrides.md});
 * this Java type is internal per {@code docs/api-surface.md}. An overlay can
 * only ever <em>modify</em> an id that is registered in code - the loader
 * drops overlays naming unknown ids, so a datapack cannot resurrect a removed
 * ability.</p>
 */
public record DefinitionOverlay(
        @Nullable String displayNameKey,
        @Nullable ResourceLocation iconId,
        @Nullable ResourceLocation category,
        @Nullable ActivationType activationType,
        @Nullable List<ResourceCost> costs,
        @Nullable String consumptionStrategy,
        @Nullable String amountResolver,
        @Nullable Set<String> tags,
        @Nullable Map<String, String> data,
        @Nullable List<Stat> stats) {

    /** Set codec for the open tag vocabulary (this DFU build has no Codec.unboundedSet). */
    private static final Codec<Set<String>> TAG_SET_CODEC =
            Codec.list(Codec.STRING).xmap(Set::copyOf, List::copyOf);

    private static final Codec<DefinitionOverlay> RECORD_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("display_name")
                    .forGetter(o -> Optional.ofNullable(o.displayNameKey())),
            ResourceLocation.CODEC.optionalFieldOf("icon")
                    .forGetter(o -> Optional.ofNullable(o.iconId())),
            ResourceLocation.CODEC.optionalFieldOf("category")
                    .forGetter(o -> Optional.ofNullable(o.category())),
            ActivationType.CODEC.optionalFieldOf("activation_type")
                    .forGetter(o -> Optional.ofNullable(o.activationType())),
            ResourceCost.CODEC.listOf().optionalFieldOf("costs")
                    .forGetter(o -> Optional.ofNullable(o.costs())),
            Codec.STRING.optionalFieldOf("consumption_strategy")
                    .forGetter(o -> Optional.ofNullable(o.consumptionStrategy())),
            Codec.STRING.optionalFieldOf("amount_resolver")
                    .forGetter(o -> Optional.ofNullable(o.amountResolver())),
            TAG_SET_CODEC.optionalFieldOf("tags")
                    .forGetter(o -> Optional.ofNullable(o.tags())),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("data")
                    .forGetter(o -> Optional.ofNullable(o.data())),
            Stat.CODEC.listOf().optionalFieldOf("stats")
                    .forGetter(o -> Optional.ofNullable(o.stats()))
    ).apply(instance, DefinitionOverlay::create));

    /**
     * The overlay codec (issue #89): a {@code costs} array replacing wholesale.
     * The legacy single {@code cost} object is <b>rejected</b> loudly - DFU
     * would silently ignore it, turning a datapack's cost change into a no-op.
     */
    public static final Codec<DefinitionOverlay> CODEC = rejectingLegacyCost(RECORD_CODEC);

    private static Codec<DefinitionOverlay> rejectingLegacyCost(Codec<DefinitionOverlay> inner) {
        return Codec.of(inner, new Decoder<DefinitionOverlay>() {
            @Override
            public <T> DataResult<Pair<DefinitionOverlay, T>> decode(DynamicOps<T> ops, T input) {
                if (new Dynamic<>(ops, input).get("cost").result().isPresent()) {
                    return DataResult.error(
                            () -> "Legacy 'cost' key removed (issue #89): use a 'costs' array");
                }
                return inner.decode(ops, input);
            }
        });
    }

    @SuppressWarnings("unused") // adapter for optional codec fields -> record
    private static DefinitionOverlay create(
            Optional<String> displayNameKey,
            Optional<ResourceLocation> iconId,
            Optional<ResourceLocation> category,
            Optional<ActivationType> activationType,
            Optional<List<ResourceCost>> costs,
            Optional<String> consumptionStrategy,
            Optional<String> amountResolver,
            Optional<Set<String>> tags,
            Optional<Map<String, String>> data,
            Optional<List<Stat>> stats) {
        return new DefinitionOverlay(
                displayNameKey.orElse(null), iconId.orElse(null), category.orElse(null),
                activationType.orElse(null), costs.orElse(null), consumptionStrategy.orElse(null),
                amountResolver.orElse(null), tags.orElse(null), data.orElse(null),
                stats.orElse(null));
    }

    public DefinitionOverlay {
        if (displayNameKey != null && displayNameKey.isBlank()) {
            throw new IllegalArgumentException("overlay display name key must not be blank");
        }
        if (consumptionStrategy != null && consumptionStrategy.isBlank()) {
            throw new IllegalArgumentException("overlay consumption strategy must not be blank");
        }
        if (amountResolver != null && amountResolver.isBlank()) {
            throw new IllegalArgumentException("overlay amount resolver must not be blank");
        }
        if (costs != null) {
            costs = List.copyOf(costs);
        }
        if (tags != null) {
            tags = Set.copyOf(tags);
            for (String tag : tags) {
                if (tag == null || tag.isBlank()) {
                    throw new IllegalArgumentException("overlay tags must not be blank");
                }
            }
        }
        if (data != null) {
            data = Map.copyOf(data);
            data.forEach((key, value) -> {
                if (key == null || key.isBlank()) {
                    throw new IllegalArgumentException("overlay data keys must not be blank");
                }
            });
        }
        if (stats != null) {
            // entries validate themselves: Stat's constructor owns label/value
            stats = List.copyOf(stats);
        }
    }

    /**
     * Applies this overlay to {@code base} at lookup: present fields replace,
     * absent fields keep the base, {@code data} merges per-key (this overlay
     * wins conflicts), {@code tags} and {@code stats} replace wholesale. A
     * no-op overlay produces a value-equal definition.
     */
    public AbilityDefinition mergeInto(AbilityDefinition base) {
        Map<String, String> mergedData = new HashMap<>(base.data());
        if (data != null) {
            mergedData.putAll(data);
        }
        return new AbilityDefinition(
                displayNameKey != null ? displayNameKey : base.displayNameKey(),
                iconId != null ? iconId : base.iconId(),
                category != null ? category : base.category(),
                activationType != null ? activationType : base.activationType(),
                costs != null ? costs : base.costs(),
                consumptionStrategy != null ? consumptionStrategy : base.consumptionStrategy(),
                amountResolver != null ? amountResolver : base.amountResolver(),
                tags != null ? tags : base.tags(),
                mergedData,
                stats != null ? stats : base.stats());
    }
}
//?} elif 1.20.1 {
/*
package org.bitwisemadness.abilitycore.registry;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.bitwisemadness.abilitycore.api.ActivationType;
import org.bitwisemadness.abilitycore.api.ResourceCost;
import org.bitwisemadness.abilitycore.api.Stat;
import org.jetbrains.annotations.Nullable;

/^*
 * A datapack's per-id definition overlay (issue #12's data-map sub-part,
 * REQ-BW-07's datapack override path). Every field mirrors
 * {@link AbilityDefinition}'s JSON shape and is optional: a present value
 * replaces the code-registered base at lookup, an absent one keeps it, and
 * {@code data} merges per-key (overlay wins conflicts, base keys are kept).
 * {@code tags} replaces wholesale when present.
 *
 * <p>The JSON here is the public contract (see {@code docs/datapack-overrides.md});
 * this Java type is internal per {@code docs/api-surface.md}. An overlay can
 * only ever <em>modify</em> an id that is registered in code - the loader
 * drops overlays naming unknown ids, so a datapack cannot resurrect a removed
 * ability.</p>
 ^/
public record DefinitionOverlay(
        @Nullable String displayNameKey,
        @Nullable ResourceLocation iconId,
        @Nullable ResourceLocation category,
        @Nullable ActivationType activationType,
        @Nullable List<ResourceCost> costs,
        @Nullable String consumptionStrategy,
        @Nullable String amountResolver,
        @Nullable Set<String> tags,
        @Nullable Map<String, String> data,
        @Nullable List<Stat> stats) {

    /^* Set codec for the open tag vocabulary (this DFU build has no Codec.unboundedSet). ^/
    private static final Codec<Set<String>> TAG_SET_CODEC =
            Codec.list(Codec.STRING).xmap(Set::copyOf, List::copyOf);

    private static final Codec<DefinitionOverlay> RECORD_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("display_name")
                    .forGetter(o -> Optional.ofNullable(o.displayNameKey())),
            ResourceLocation.CODEC.optionalFieldOf("icon")
                    .forGetter(o -> Optional.ofNullable(o.iconId())),
            ResourceLocation.CODEC.optionalFieldOf("category")
                    .forGetter(o -> Optional.ofNullable(o.category())),
            ActivationType.CODEC.optionalFieldOf("activation_type")
                    .forGetter(o -> Optional.ofNullable(o.activationType())),
            ResourceCost.CODEC.listOf().optionalFieldOf("costs")
                    .forGetter(o -> Optional.ofNullable(o.costs())),
            Codec.STRING.optionalFieldOf("consumption_strategy")
                    .forGetter(o -> Optional.ofNullable(o.consumptionStrategy())),
            Codec.STRING.optionalFieldOf("amount_resolver")
                    .forGetter(o -> Optional.ofNullable(o.amountResolver())),
            TAG_SET_CODEC.optionalFieldOf("tags")
                    .forGetter(o -> Optional.ofNullable(o.tags())),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("data")
                    .forGetter(o -> Optional.ofNullable(o.data())),
            Stat.CODEC.listOf().optionalFieldOf("stats")
                    .forGetter(o -> Optional.ofNullable(o.stats()))
    ).apply(instance, DefinitionOverlay::create));

    /^*
     * The overlay codec (issue #89): a {@code costs} array replacing wholesale.
     * The legacy single {@code cost} object is <b>rejected</b> loudly - DFU
     * would silently ignore it, turning a datapack's cost change into a no-op.
     * StrictOptionalFields guards present values: this line's DFU would
     * otherwise drop a broken value as if the key were absent.
     ^/
    public static final Codec<DefinitionOverlay> CODEC = StrictOptionalFields
            .rejectingBrokenValues(rejectingLegacyCost(RECORD_CODEC), Map.of(
                    "display_name", Codec.STRING,
                    "icon", ResourceLocation.CODEC,
                    "category", ResourceLocation.CODEC,
                    "activation_type", ActivationType.CODEC,
                    "costs", ResourceCost.CODEC.listOf(),
                    "consumption_strategy", Codec.STRING,
                    "amount_resolver", Codec.STRING,
                    "tags", TAG_SET_CODEC,
                    "data", Codec.unboundedMap(Codec.STRING, Codec.STRING),
                    "stats", Stat.CODEC.listOf()));

    private static Codec<DefinitionOverlay> rejectingLegacyCost(Codec<DefinitionOverlay> inner) {
        return Codec.of(inner, new Decoder<DefinitionOverlay>() {
            @Override
            public <T> DataResult<Pair<DefinitionOverlay, T>> decode(DynamicOps<T> ops, T input) {
                if (new Dynamic<>(ops, input).get("cost").result().isPresent()) {
                    return DataResult.error(
                            () -> "Legacy 'cost' key removed (issue #89): use a 'costs' array");
                }
                return inner.decode(ops, input);
            }
        });
    }

    @SuppressWarnings("unused") // adapter for optional codec fields -> record
    private static DefinitionOverlay create(
            Optional<String> displayNameKey,
            Optional<ResourceLocation> iconId,
            Optional<ResourceLocation> category,
            Optional<ActivationType> activationType,
            Optional<List<ResourceCost>> costs,
            Optional<String> consumptionStrategy,
            Optional<String> amountResolver,
            Optional<Set<String>> tags,
            Optional<Map<String, String>> data,
            Optional<List<Stat>> stats) {
        return new DefinitionOverlay(
                displayNameKey.orElse(null), iconId.orElse(null), category.orElse(null),
                activationType.orElse(null), costs.orElse(null), consumptionStrategy.orElse(null),
                amountResolver.orElse(null), tags.orElse(null), data.orElse(null),
                stats.orElse(null));
    }

    public DefinitionOverlay {
        if (displayNameKey != null && displayNameKey.isBlank()) {
            throw new IllegalArgumentException("overlay display name key must not be blank");
        }
        if (consumptionStrategy != null && consumptionStrategy.isBlank()) {
            throw new IllegalArgumentException("overlay consumption strategy must not be blank");
        }
        if (amountResolver != null && amountResolver.isBlank()) {
            throw new IllegalArgumentException("overlay amount resolver must not be blank");
        }
        if (costs != null) {
            costs = List.copyOf(costs);
        }
        if (tags != null) {
            tags = Set.copyOf(tags);
            for (String tag : tags) {
                if (tag == null || tag.isBlank()) {
                    throw new IllegalArgumentException("overlay tags must not be blank");
                }
            }
        }
        if (data != null) {
            data = Map.copyOf(data);
            data.forEach((key, value) -> {
                if (key == null || key.isBlank()) {
                    throw new IllegalArgumentException("overlay data keys must not be blank");
                }
            });
        }
        if (stats != null) {
            // entries validate themselves: Stat's constructor owns label/value
            stats = List.copyOf(stats);
        }
    }

    /^*
     * Applies this overlay to {@code base} at lookup: present fields replace,
     * absent fields keep the base, {@code data} merges per-key (this overlay
     * wins conflicts), {@code tags} and {@code stats} replace wholesale. A
     * no-op overlay produces a value-equal definition.
     ^/
    public AbilityDefinition mergeInto(AbilityDefinition base) {
        Map<String, String> mergedData = new HashMap<>(base.data());
        if (data != null) {
            mergedData.putAll(data);
        }
        return new AbilityDefinition(
                displayNameKey != null ? displayNameKey : base.displayNameKey(),
                iconId != null ? iconId : base.iconId(),
                category != null ? category : base.category(),
                activationType != null ? activationType : base.activationType(),
                costs != null ? costs : base.costs(),
                consumptionStrategy != null ? consumptionStrategy : base.consumptionStrategy(),
                amountResolver != null ? amountResolver : base.amountResolver(),
                tags != null ? tags : base.tags(),
                mergedData,
                stats != null ? stats : base.stats());
    }
}
*/
//?}
