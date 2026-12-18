package org.bitwisemadness.abilitycore;

import com.mojang.logging.LogUtils;
import org.bitwisemadness.abilitycore.activation.ActivationHandlerRegistry;
import org.bitwisemadness.abilitycore.activation.ActivationPipeline;
import org.bitwisemadness.abilitycore.activation.EligibilityChain;
import org.bitwisemadness.abilitycore.activation.ExternalCooldownStep;
import org.bitwisemadness.abilitycore.activation.ResourceChargeStep;
import org.bitwisemadness.abilitycore.activation.TargetValidationStep;
import org.slf4j.Logger;

/**
 * Shared identity + canonical activation statics readable from every loader
 * arm. The mod class ({@code AbilityCore}) is loader-side: its neoforge and
 * forge arms construct the config specs and the mod-bus wiring, and the
 * fabric node has no mod class at all - so the statics that fabric-live
 * consumers read (the provider-adapter registry today, {@code
 * AbilityDiscovery#isResolvable} in particular) live here, and the loader
 * arms alias them in place to keep every existing {@code AbilityCore.X}
 * read site compiling unchanged.
 */
public final class AbilityCoreConstants {

    public static final String MOD_ID = "ability_core";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Canonical provider-adapter registry (REQ-CORE-02/03). */
    public static final ActivationHandlerRegistry HANDLERS = new ActivationHandlerRegistry();

    /** Canonical pipeline instance sharing HANDLERS (REQ-CORE-02). */
    public static final ActivationPipeline PIPELINE = new ActivationPipeline(HANDLERS);

    /** Canonical eligibility chain (REQ-CORE-07). */
    public static final EligibilityChain ELIGIBILITY = new EligibilityChain();

    private AbilityCoreConstants() {
    }

    /**
     * Wires the four built-in pipeline steps onto {@link #PIPELINE} - the
     * registration half of the spec loaders' mod construction. Call once at
     * mod init: the neoforge/forge constructors invoke it from their
     * constructors, the fabric entrypoint from {@code onInitialize}.
     */
    public static void registerPipelineSteps() {
        PIPELINE.registerStep(ActivationPipeline.PipelinePhase.ELIGIBILITY, TargetValidationStep.INSTANCE);
        PIPELINE.registerStep(ActivationPipeline.PipelinePhase.ELIGIBILITY, ELIGIBILITY.asStep());
        PIPELINE.registerStep(ActivationPipeline.PipelinePhase.COOLDOWN, ExternalCooldownStep.INSTANCE);
        PIPELINE.registerStep(ActivationPipeline.PipelinePhase.RESOURCE, ResourceChargeStep.INSTANCE);
    }
}
