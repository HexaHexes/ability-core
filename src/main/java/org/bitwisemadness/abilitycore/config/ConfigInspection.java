package org.bitwisemadness.abilitycore.config;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.slf4j.Logger;

/**
 * Wires the loud file inspection into core's own config lifecycle
 * (REQ-CFG-03, issue #10): every {@code ModConfigEvent.Loading} /
 * {@code Reloading} of a core spec re-reads the file on disk - the
 * operator's original, since NeoForge corrects only the in-memory model -
 * and logs unknown keys and corrected values <b>with their key names</b>.
 *
 * <p>Consumers copy this one-liner wiring for their own specs (see
 * {@code docs/config.md}). The handler never throws: an inspection problem
 * must never fail a config load.</p>
 */
@Mod.EventBusSubscriber(modid = AbilityCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ConfigInspection {

    private static final Logger LOGGER = LogUtils.getLogger();

    private ConfigInspection() {
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        inspect(event);
    }

    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        inspect(event);
    }

    private static void inspect(ModConfigEvent event) {
        try {
            ModConfig config = event.getConfig();
            IConfigSpec registered = config.getSpec();
            ForgeConfigSpec spec = registered == CoreConfig.SERVER_SPEC ? CoreConfig.SERVER_SPEC
                    : registered == CoreConfig.CLIENT_SPEC ? CoreConfig.CLIENT_SPEC : null;
            if (spec == null) {
                return; // not a core spec (shared mod bus, foreign configs)
            }
            ConfigDiagnostics.inspectFile(spec, config.getFullPath(), config.getFileName());
        } catch (RuntimeException e) {
            LOGGER.warn("Config inspection failed for {}", event.getConfig().getFileName(), e);
        }
    }
}
