//? if !fabric {
package org.bitwisemadness.abilitycore.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.mastery.MasteryCurve;
import org.junit.jupiter.api.Test;

/**
 * The mastery view aggregation (REQ-CORE-12): levels derive from the
 * curve, and the aggregate that effect handlers scale on is
 * ownLevel + full target levels - the same list that routes XP out
 * empowers the caster back at full strength (shares never weight it).
 */
class MasteryViewTest {

    private static final ResourceLocation ABILITY =
            //? if 1.21.1 {
            ResourceLocation.fromNamespaceAndPath("tensura", "view_probe");
            //?} elif 1.20.1 {
            /*
            new ResourceLocation("tensura", "view_probe");
            */
            //?}
    private static final MasteryTarget FIRE =
            //? if 1.21.1 {
            MasteryTarget.category(ResourceLocation.fromNamespaceAndPath("tensura", "fire"));
            //?} elif 1.20.1 {
            /*
            MasteryTarget.category(new ResourceLocation("tensura", "fire"));
            */
            //?}
    private static final MasteryTarget BLAZE =
            //? if 1.21.1 {
            MasteryTarget.ability(ResourceLocation.fromNamespaceAndPath("tensura", "blaze"));
            //?} elif 1.20.1 {
            /*
            MasteryTarget.ability(new ResourceLocation("tensura", "blaze"));
            */
            //?}

    // linear curve: base 100, growth 1 -> every 100 XP is one level
    private static MasteryView view(MasterySpec spec, double ownXp,
            Map<MasteryTarget, Double> stored) {
        return MasteryView.build(spec, ownXp, target -> stored.getOrDefault(target, 0.0),
                xp -> MasteryCurve.level(xp, 100.0, 1.0), Integer.MAX_VALUE);
    }

    @Test
    void aggregateIsOwnLevelPlusFullTargetLevels() {
        MasterySpec spec = MasterySpec.gained(10.0)
                .withShare(FIRE, 0.5)
                .withShare(BLAZE, 0.25);
        MasteryView built = view(spec, 300.0, Map.of(FIRE, 100.0, BLAZE, 200.0));

        assertEquals(3, built.ownLevel(), "300 XP on a 100-step curve");
        assertEquals(1, built.targets().get(0).level(), "fire at 100 XP = level 1");
        assertEquals(2, built.targets().get(1).level(), "blaze at 200 XP = level 2");
        // Full contributions: 3 + 1 + 2 = 6.0 - the 0.5/0.25 shares
        // route XP only and never weight the effect input
        assertEquals(6.0, built.aggregateLevel(), 1e-9);
        assertEquals(0.5, built.targets().get(0).share(), 1e-9,
                "the XP share stays recorded on the target row");
        assertEquals(300.0, built.ownXp());
    }

    @Test
    void noSharesMeansTheAggregateIsTheOwnLevel() {
        MasteryView built = view(MasterySpec.gained(10.0), 250.0, Map.of());
        assertEquals(2, built.ownLevel());
        assertEquals(2.0, built.aggregateLevel(), 1e-9);
        assertTrue(built.targets().isEmpty());
    }

    @Test
    void emptyViewIsInert() {
        MasteryView empty = MasteryView.empty();
        assertEquals(0.0, empty.ownXp());
        assertEquals(0, empty.ownLevel());
        assertEquals(0.0, empty.aggregateLevel(), 1e-9);
        assertTrue(empty.targets().isEmpty());
    }

    @Test
    void targetsAreUnmodifiable() {
        MasteryView built = view(MasterySpec.gained(1.0).withShare(FIRE, 1.0), 0.0, Map.of());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> built.targets().add(null), "view records never leak mutable lists");
    }

    @Test
    void hardCeilingClampsTheOwnLevelAndAggregate() {
        MasterySpec spec = MasterySpec.gained(10.0);
        var capped = MasteryView.build(spec, 10_000.0, target -> 0.0,
                xp -> MasteryCurve.level(xp, 100.0, 1.15), 3);
        assertEquals(3, capped.ownLevel(), "a HARD ceiling stops the own level");
        assertEquals(3.0, capped.aggregateLevel(), 1e-9,
                "and the aggregate carries the clamped term (no shares)");
        var uncapped = MasteryView.build(spec, 10_000.0, target -> 0.0,
                xp -> MasteryCurve.level(xp, 100.0, 1.15), Integer.MAX_VALUE);
        assertTrue(uncapped.ownLevel() > 3, "no ceiling, no clamp");

        // a shared target feeds the aggregate too (the school-mastery
        // shape): a HARD ceiling clamps the EFFECT INPUT while SOFT
        // keeps the full sum
        MasterySpec shared = spec.withShare(FIRE, 0.5);
        var hardShared = MasteryView.build(shared, 10_000.0, target -> 1_000.0,
                xp -> MasteryCurve.level(xp, 100.0, 1.15), 3);
        assertEquals(3.0, hardShared.aggregateLevel(), 1e-9,
                "a full contribution can never push the aggregate past the ceiling, got "
                        + hardShared.aggregateLevel());
        var softShared = MasteryView.build(shared, 10_000.0, target -> 1_000.0,
                xp -> MasteryCurve.level(xp, 100.0, 1.15), Integer.MAX_VALUE);
        assertTrue(softShared.aggregateLevel() > 3.0,
                "SOFT keeps the full aggregate, got " + softShared.aggregateLevel());
    }

    @Test
    void ownLevelOnlyDropsTheTargetTermsButKeepsTheTargets() {
        // channel v6's "no mastery ability feeds this" read: the pane's
        // parenthetical subtracts it from the full read, so the target
        // terms must go while the target list stays for handlers
        MasterySpec spec = MasterySpec.gained(10.0)
                .withShare(FIRE, 0.5)
                .withShare(BLAZE, 0.25);
        MasteryView built = view(spec, 300.0, Map.of(FIRE, 100.0, BLAZE, 200.0));
        MasteryView own = built.ownLevelOnly();

        assertEquals(3.0, own.aggregateLevel(), 1e-9,
                "the aggregate collapses to the own level alone");
        assertEquals(3, own.ownLevel(), "the own level is untouched");
        assertEquals(300.0, own.ownXp(), "the own XP is untouched");
        assertEquals(built.targets(), own.targets(),
                "the target list stays - a view-reading handler answers alike");
    }
}
//?}
