//? if !fabric {
package org.bitwisemadness.abilitycore.activation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.ResourceConsumersDeclarations;
import org.bitwisemadness.abilitycore.api.AbilityDefinition;
import org.bitwisemadness.abilitycore.api.ActivationOutcome;
import org.bitwisemadness.abilitycore.api.ActivationRequest;
import org.bitwisemadness.abilitycore.api.ActivationResult;
import org.bitwisemadness.abilitycore.api.ActivationSource;
import org.bitwisemadness.abilitycore.api.ActivationType;
import org.bitwisemadness.abilitycore.api.AmountResolvers;
import org.bitwisemadness.abilitycore.api.ChargingModel;
import org.bitwisemadness.abilitycore.api.ConsumptionStrategies;
import org.bitwisemadness.abilitycore.api.CooldownContract;
import org.bitwisemadness.abilitycore.api.CooldownOwners;
import org.bitwisemadness.abilitycore.api.CooldownTracker;
import org.bitwisemadness.abilitycore.api.ResourceCost;
import org.bitwisemadness.abilitycore.registry.AbilityRegistries;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Cooldown ownership and pipeline integration (REQ-CORE-05 acceptance:
 * exactly one owner per ability, NATIVE untouched by core, EXTERNAL gate
 * pre-activation, start post-activation, HANDLER gate asked with the whole
 * request and never started by core, failures logged not refused).
 */
class ExternalCooldownTest {

    //? if 1.21.1 {
    private static final ResourceLocation COOLED = ResourceLocation.fromNamespaceAndPath("tensura", "cooled");
    private static final ResourceLocation NATIVE = ResourceLocation.fromNamespaceAndPath("tensura", "native_cd");
    private static final ResourceLocation UNKNOWN = ResourceLocation.fromNamespaceAndPath("tensura", "unknown");
    private static final ResourceLocation HANDLED = ResourceLocation.fromNamespaceAndPath("tensura", "handled_cd");
    //?} elif 1.20.1 {
    /*
    private static final ResourceLocation COOLED = new ResourceLocation("tensura", "cooled");
    private static final ResourceLocation NATIVE = new ResourceLocation("tensura", "native_cd");
    private static final ResourceLocation UNKNOWN = new ResourceLocation("tensura", "unknown");
    private static final ResourceLocation HANDLED = new ResourceLocation("tensura", "handled_cd");
    */
    //?}

    private ActivationHandlerRegistry handlers;
    private ActivationPipeline pipeline;
    private Registry<AbilityDefinition> previousRegistry;
    private final List<String> trace = new ArrayList<>();
    private final List<Long> startedDurations = new ArrayList<>();
    private final List<ActivationRequest> handlerReads = new ArrayList<>();

    private long stubRemaining = 0L;
    private long stubHandlerRemaining = 0L;

    @BeforeEach
    void setUp() {
        handlers = new ActivationHandlerRegistry();
        pipeline = new ActivationPipeline(handlers);
        pipeline.registerStep(ActivationPipeline.PipelinePhase.COOLDOWN, ExternalCooldownStep.INSTANCE);
        previousRegistry = AbilityRegistries.registry();
        var fixture = new MappedRegistry<AbilityDefinition>(
                AbilityRegistries.ABILITY_REGISTRY_KEY, Lifecycle.stable(), false);
        Registry.register(fixture, COOLED, def(new ResourceCost(ResourceConsumersDeclarations.RESOURCE, 10.0)));
        Registry.register(fixture, NATIVE, def(null));
        Registry.register(fixture, HANDLED, def(null));
        AbilityRegistries.installRegistryForTests(fixture);
        // COOLED declares a cost, so the RESOURCE phase needs a consumer: sufficient by default
        ResourceConsumersDeclarations.sufficient();
        startedDurations.clear();
        trace.clear();
        handlerReads.clear();
        stubHandlerRemaining = 0L;
    }

    @AfterEach
    void tearDown() {
        AbilityRegistries.installRegistryForTests(previousRegistry);
        CooldownOwners.remove(COOLED);
        CooldownOwners.remove(NATIVE);
        CooldownOwners.remove(UNKNOWN);
        CooldownOwners.remove(HANDLED);
        ResourceConsumersDeclarations.reset();
    }

    private static AbilityDefinition def(ResourceCost cost) {
        return new AbilityDefinition(
                "tensura.skill.cd", null,
                //? if 1.21.1 {
                ResourceLocation.fromNamespaceAndPath("tensura", "skill"),
                //?} elif 1.20.1 {
                /*
                new ResourceLocation("tensura", "skill"),
                */
                //?}
                ActivationType.INSTANT, cost == null ? List.of() : List.of(cost),
                ConsumptionStrategies.ALL, AmountResolvers.STATIC, Set.of(), Map.of());
    }

    /** Player-null-safe stub: reports a settable remaining value, records starts. */
    private CooldownTracker stubTracker() {
        return new CooldownTracker() {
            @Override
            public long remainingTicks(ResourceLocation abilityId, net.minecraft.server.level.ServerPlayer player) {
                return stubRemaining;
            }

            @Override
            public void start(ResourceLocation abilityId, net.minecraft.server.level.ServerPlayer player,
                    long durationTicks) {
                startedDurations.add(durationTicks);
                stubRemaining = durationTicks; // started -> now cooling
            }
        };
    }

    private ActivationRequest request(ResourceLocation id) {
        return ActivationRequest.of(id, ActivationSource.DIRECT_SLOT);
    }

    @Test
    void externalCooldownStartsOnlyAfterSuccessfulActivation() {
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker());
        handlers.register(COOLED, (req, player) -> {
            trace.add("activate");
            return ActivationResult.ACTED;
        });

        assertTrue(startedDurations.isEmpty(), "no cooldown before any activation");
        var first = pipeline.run(request(COOLED), null);
        assertEquals(ActivationOutcome.ACTED, first.outcome());
        assertEquals(List.of(100L), startedDurations, "start happens post-activation with the declared duration");
        // core#16: the contract reads the same tracker the gate reads
        assertEquals(Optional.of(Duration.ofMillis(100L * 50L)),
                CooldownContract.remaining(COOLED, null));
    }

    @Test
    void coolingAbilityIsRefusedPreActivationWithoutInvokingProvider() {
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker());
        handlers.register(COOLED, (req, player) -> {
            trace.add("activate");
            return ActivationResult.ACTED;
        });

        assertEquals(ActivationOutcome.ACTED, pipeline.run(request(COOLED), null).outcome());
        stubRemaining = 100L; // simulate being on cooldown

        var second = pipeline.run(request(COOLED), null);
        assertEquals(ActivationOutcome.REFUSED_COOLDOWN, second.outcome());
        assertTrue(trace.size() == 1, "provider must not run while cooling");
        assertEquals(1, startedDurations.size(), "no cooldown restart on a refused attempt");
    }

    @Test
    void nativeCooldownAbilitiesAreUntouchedByCore() {
        handlers.register(NATIVE, (req, player) -> {
            trace.add("activate-" + trace.size());
            return ActivationResult.ACTED;
        });
        // no declaration at all -> default NATIVE

        assertEquals(ActivationOutcome.ACTED, pipeline.run(request(NATIVE), null).outcome());
        assertEquals(ActivationOutcome.ACTED, pipeline.run(request(NATIVE), null).outcome());
        assertTrue(startedDurations.isEmpty(), "core never starts native cooldowns");
        assertTrue(CooldownOwners.trackerFor(NATIVE).isEmpty());
    }

    @Test
    void ownershipIsExclusiveAndFailClosed() {
        CooldownOwners.declareNative(NATIVE);
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker()); // ensure present for the conflict case
        assertThrows(IllegalStateException.class,
                () -> CooldownOwners.declareExternal(NATIVE, 100L, stubTracker()),
                "dual-owner declaration must fail");
        assertThrows(IllegalStateException.class,
                () -> CooldownOwners.declareNative(COOLED));
        assertEquals(CooldownOwners.Owner.NATIVE, CooldownOwners.ownerOf(NATIVE));

        assertThrows(IllegalArgumentException.class,
                () -> CooldownOwners.declareExternal(COOLED, 0L, stubTracker()),
                "EXTERNAL requires a positive duration");
        assertThrows(IllegalArgumentException.class,
                () -> CooldownOwners.declareExternal(COOLED, -5L, stubTracker()));
        assertThrows(IllegalArgumentException.class,
                () -> CooldownOwners.declareExternal(COOLED, 100L, null),
                "EXTERNAL requires a tracker");
        // fail-closed default for undeclared ids
        assertEquals(CooldownOwners.Owner.NATIVE, CooldownOwners.ownerOf(UNKNOWN));
    }

    @Test
    void chargeFailureDoesNotPreventCooldownStart() {
        // post-activation failures are independent: the charge action throws
        // (logged), the cooldown still starts - truthfulness: ACTED is ACTED.
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker());
        handlers.register(COOLED, (req, player) -> ActivationResult.ACTED, ChargingModel.EXTERNAL);
        ResourceConsumersDeclarations.throwing();

        var result = pipeline.run(request(COOLED), null);
        assertEquals(ActivationOutcome.ACTED, result.outcome());
        assertEquals(List.of(100L), startedDurations, "cooldown start is independent of charge failure");
    }

    @Test
    void refusedActivationDoesNotStartExternalCooldown() {
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker());
        handlers.register(COOLED, (req, player) ->
                ActivationResult.refused(ActivationOutcome.REFUSED_INVALID_TARGET));

        var result = pipeline.run(request(COOLED), null);
        assertEquals(ActivationOutcome.REFUSED_INVALID_TARGET, result.outcome());
        assertTrue(startedDurations.isEmpty(), "a refused activation never starts a cooldown");
    }

    @Test
    void declarationsSurviveIndependentRemove() {
        CooldownOwners.declareExternal(COOLED, 100L, stubTracker());
        assertTrue(CooldownOwners.remove(COOLED));
        assertFalse(CooldownOwners.remove(COOLED), "second removal is a no-op");
        assertEquals(CooldownOwners.Owner.NATIVE, CooldownOwners.ownerOf(COOLED));
    }

    @Test
    void handlerGateRefusesWithTheRequestsContext() {
        CooldownOwners.declareHandler(HANDLED, (req, player) -> {
            handlerReads.add(req);
            return stubHandlerRemaining;
        });
        handlers.register(HANDLED, (req, player) -> {
            trace.add("activate");
            return ActivationResult.ACTED;
        });

        assertEquals(ActivationOutcome.ACTED, pipeline.run(request(HANDLED), null).outcome());
        assertEquals(1, handlerReads.size(), "the gate asks the handler once per attempt");

        stubHandlerRemaining = 40L; // this spell (slot) is cooling
        var refused = pipeline.run(request(HANDLED).withSlot(3).withMode("fireball"), null);
        assertEquals(ActivationOutcome.REFUSED_COOLDOWN, refused.outcome());
        assertEquals(1, trace.size(), "provider must not run while the handler gates");
        ActivationRequest gated = handlerReads.get(1);
        assertEquals(3, gated.slotContext(), "the handler sees the slot context - the per-spell seam");
        assertEquals("fireball", gated.modeContext(), "and the mode context - the per-mode seam");
    }

    @Test
    void coreNeverStartsHandlerCooldowns() {
        CooldownOwners.declareHandler(HANDLED, (req, player) -> 0L);
        handlers.register(HANDLED, (req, player) -> ActivationResult.ACTED);

        assertEquals(ActivationOutcome.ACTED, pipeline.run(request(HANDLED), null).outcome());
        assertTrue(startedDurations.isEmpty(), "core never starts handler cooldowns - the domain does");
        assertTrue(CooldownOwners.trackerFor(HANDLED).isEmpty(), "no core tracker for a handler-owned id");
        assertEquals(0L, CooldownOwners.declaredDurationTicks(HANDLED),
                "no core duration for a handler-owned id");
    }

    @Test
    void contractAnswersUnknownForHandlerOwnedIds() {
        CooldownOwners.declareHandler(HANDLED, (req, player) -> 77L);
        // The handler answers only with a request; this id-level facade has
        // none - it must stay unknown rather than guess a spell or mode.
        assertTrue(CooldownContract.remaining(HANDLED, null).isEmpty(),
                "HANDLER ids are unknown at the id-level contract");
        assertFalse(CooldownContract.isOnCooldown(HANDLED, null),
                "unknown is never a cooldown claim");
    }

    @Test
    void handlerDeclarationsAreExclusiveAndFailClosed() {
        CooldownOwners.declareHandler(HANDLED, (req, player) -> 0L);
        assertThrows(IllegalStateException.class,
                () -> CooldownOwners.declareExternal(HANDLED, 100L, stubTracker()),
                "dual-owner declaration must fail");
        assertThrows(IllegalStateException.class,
                () -> CooldownOwners.declareNative(HANDLED));
        assertThrows(IllegalArgumentException.class,
                () -> CooldownOwners.declareHandler(HANDLED, null),
                "a handler declaration without a handler gates nothing");
        assertEquals(CooldownOwners.Owner.HANDLER, CooldownOwners.ownerOf(HANDLED));
        assertNotNull(CooldownOwners.handlerFor(HANDLED), "handlerFor answers the declared handler");
        assertNull(CooldownOwners.handlerFor(NATIVE), "non-handler owners answer null");
        assertNull(CooldownOwners.handlerFor(UNKNOWN), "undeclared ids answer null");
    }
}
//?}
