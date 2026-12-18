//? if fabric {
/*package org.bitwisemadness.abilitycore.fabric;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;

/^*
 * The fabric entrypoint. Phases 1-2t wire the config branch
 * ({@code config/ability_core.json}), the registry carrier with its
 * definition overlay reload listener and its login/reload client push,
 * the mastery storage (the world-level SavedData store and the
 * server-data reload listeners for the mastery level tables and spec
 * overlays), the activation pipeline (the canonical statics from
 * {@code AbilityCoreConstants} with the four built-in steps registered
 * at init), the sync payloads (the registrar's codecs and the C2S
 * receivers), and the built-in cost providers. Persistence (beyond the
 * mastery store) and the command fabric branches land in the following
 * phases, each its own PR.
 ^/
public final class AbilityCoreFabric implements ModInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        org.bitwisemadness.abilitycore.config.CoreConfig.register();
        org.bitwisemadness.abilitycore.registry.AbilityRegistries.register();
        org.bitwisemadness.abilitycore.registry.DefinitionOverlays.register();
        org.bitwisemadness.abilitycore.mastery.MasteryAttachments.register();
        org.bitwisemadness.abilitycore.mastery.MasteryOverlays.register();
        org.bitwisemadness.abilitycore.mastery.MasteryLevelsListener.register();
        org.bitwisemadness.abilitycore.sync.NetworkRegistration.register();
        org.bitwisemadness.abilitycore.AbilityCoreConstants.registerPipelineSteps();
        // Built-in resource pairs (issue #88): providers first, then their
        // consumers - init-time registration per the timing contract
        org.bitwisemadness.abilitycore.BuiltinResources.registerAll();
        LOGGER.info("Ability Core (fabric) initialized - Phase 2t: the sync payloads + the built-in resources");
    }
}

*///?}
