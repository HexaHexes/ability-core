//? if fabric {
/*package org.bitwisemadness.abilitycore.fabric;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;

/^*
 * The fabric entrypoint. Phase 1 shipped the loader presence: the
 * loader-neutral surface (the activation pipeline, the contracts, the
 * mastery logic, the state) compiles and tests on this node. Phase 2b
 * wires the config's fabric branch ({@code config/ability_core.json});
 * the registry, persistence and command fabric branches land in the
 * following phases, each its own PR.
 ^/
public final class AbilityCoreFabric implements ModInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        org.bitwisemadness.abilitycore.config.CoreConfig.register();
        LOGGER.info("Ability Core (fabric) initialized - Phase 2b: the config branch");
    }
}

*///?}
