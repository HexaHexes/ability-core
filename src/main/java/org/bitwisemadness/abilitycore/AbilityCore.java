//? if neoforge {
package org.bitwisemadness.abilitycore;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.bitwisemadness.abilitycore.activation.ActivationHandlerRegistry;
import org.bitwisemadness.abilitycore.activation.ActivationPipeline;
import org.bitwisemadness.abilitycore.activation.EligibilityChain;
import org.bitwisemadness.abilitycore.config.CoreConfig;
import org.bitwisemadness.abilitycore.mastery.MasteryAttachments;
import org.bitwisemadness.abilitycore.registry.AbilityRegistries;
import org.slf4j.Logger;

/**
 * Ability Core entry point.
 */
@Mod(AbilityCore.MOD_ID)
public final class AbilityCore {

    public static final String MOD_ID = AbilityCoreConstants.MOD_ID;
    public static final Logger LOGGER = AbilityCoreConstants.LOGGER;

    /** Canonical provider-adapter registry (REQ-CORE-02/03). */
    public static final ActivationHandlerRegistry HANDLERS = AbilityCoreConstants.HANDLERS;

    /** Canonical pipeline instance sharing HANDLERS (REQ-CORE-02). */
    public static final ActivationPipeline PIPELINE = AbilityCoreConstants.PIPELINE;

    /** Canonical eligibility chain (REQ-CORE-07). */
    public static final EligibilityChain ELIGIBILITY = AbilityCoreConstants.ELIGIBILITY;

    public AbilityCore(IEventBus modBus, ModContainer modContainer) {
        // Reference SERVER + CLIENT registration for the config contract
        // (issue #9; docs/config.md): SERVER is the authority channel, the
        // CLIENT spec simply never loads on a dedicated server.
        modContainer.registerConfig(ModConfig.Type.SERVER, CoreConfig.SERVER_SPEC, "ability_core-server.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, CoreConfig.CLIENT_SPEC, "ability_core-client.toml");
        modBus.addListener(AbilityRegistries::onNewRegistry);
        MasteryAttachments.register(modBus);
        AbilityCoreConstants.registerPipelineSteps();
        // Built-in resource pairs (issue #88): providers first, then their
        // consumers - construction-time registration per the timing contract
        BuiltinResources.registerAll();
        LOGGER.info("Ability Core initialized");
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.bitwisemadness.abilitycore.activation.ActivationHandlerRegistry;
import org.bitwisemadness.abilitycore.activation.ActivationPipeline;
import org.bitwisemadness.abilitycore.activation.EligibilityChain;
import org.bitwisemadness.abilitycore.config.CoreConfig;
import org.bitwisemadness.abilitycore.mastery.MasteryAttachments;
import org.bitwisemadness.abilitycore.registry.AbilityRegistries;
import org.bitwisemadness.abilitycore.sync.NetworkRegistration;
import org.slf4j.Logger;

/^*
 * Ability Core entry point.
 ^/
@Mod(AbilityCore.MOD_ID)
public final class AbilityCore {

    public static final String MOD_ID = AbilityCoreConstants.MOD_ID;
    public static final Logger LOGGER = AbilityCoreConstants.LOGGER;

    /^* Canonical provider-adapter registry (REQ-CORE-02/03). ^/
    public static final ActivationHandlerRegistry HANDLERS = AbilityCoreConstants.HANDLERS;

    /^* Canonical pipeline instance sharing HANDLERS (REQ-CORE-02). ^/
    public static final ActivationPipeline PIPELINE = AbilityCoreConstants.PIPELINE;

    /^* Canonical eligibility chain (REQ-CORE-07). ^/
    public static final EligibilityChain ELIGIBILITY = AbilityCoreConstants.ELIGIBILITY;

    public AbilityCore(FMLJavaModLoadingContext context) {
        // Config contract (issue #9; docs/config.md): SERVER is the authority
        // channel, CLIENT never loads on a dedicated server; the file names are
        // Forge's defaults - the same two the neoforge line registers explicitly.
        context.registerConfig(ModConfig.Type.SERVER, CoreConfig.SERVER_SPEC);
        context.registerConfig(ModConfig.Type.CLIENT, CoreConfig.CLIENT_SPEC);
        IEventBus modBus = context.getModEventBus();
        modBus.addListener(AbilityRegistries::onNewRegistry);
        // The vanilla registry view arrives with its RegisterEvent (forge is
        // IForgeRegistry-first; see AbilityRegistries).
        modBus.addListener(AbilityRegistries::onRegister);
        MasteryAttachments.register(modBus);
        // Forge has no RegisterPayloadHandlersEvent: the channel exists from
        // construction on, which is when the handshake starts advertising it -
        // the versioned/optional registrar in SimpleChannel spelling (ADR-003).
        NetworkRegistration.register();
        AbilityCoreConstants.registerPipelineSteps();
        // Built-in resource pairs (issue #88): providers first, then their
        // consumers - construction-time registration per the timing contract
        BuiltinResources.registerAll();
        LOGGER.info("Ability Core initialized");
    }
}

*/
//?}
