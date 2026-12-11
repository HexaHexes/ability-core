//? if fabric {
/*package org.bitwisemadness.abilitycore.fabric;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;

/^*
 * The fabric entrypoint. Phase 1 ships the loader presence: the
 * loader-neutral surface (the activation pipeline, the contracts, the
 * mastery logic, the state) compiles and tests on this node. The
 * registry, config, persistence and command fabric branches land in the
 * following phases, each its own PR - so this hook wires nothing yet.
 ^/
public final class AbilityCoreFabric implements ModInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        LOGGER.info("Ability Core (fabric) initialized - Phase 1: the loader-neutral surface");
    }
}

*///?}
