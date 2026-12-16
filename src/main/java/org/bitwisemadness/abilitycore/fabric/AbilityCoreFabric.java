//? if fabric {
/*package org.bitwisemadness.abilitycore.fabric;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;

/^*
 * The fabric entrypoint. Phases 1-2c-3 wire the config branch
 * ({@code config/ability_core.json}) and the mastery storage: the
 * world-level SavedData store and the server-data reload listeners for
 * the mastery level tables and spec overlays. The registry, persistence
 * (beyond the mastery store) and command fabric branches land in the
 * following phases, each its own PR.
 ^/
public final class AbilityCoreFabric implements ModInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        org.bitwisemadness.abilitycore.config.CoreConfig.register();
        org.bitwisemadness.abilitycore.mastery.MasteryAttachments.register();
        org.bitwisemadness.abilitycore.mastery.MasteryOverlays.register();
        org.bitwisemadness.abilitycore.mastery.MasteryLevelsListener.register();
        LOGGER.info("Ability Core (fabric) initialized - Phase 2c-3: the config + mastery storage");
    }
}

*///?}
