package org.bitwisemadness.abilitycore.gametest;

import com.electronwill.nightconfig.core.file.FileWatcher;
import java.nio.file.Paths;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.abilitycore.AbilityCore;

/**
 * GameTestServer environment fixes. This class lives only in the gametest
 * source set (the jar packages main alone) but registers like any other
 * subscriber, because the dev runs join both source sets into the mod.
 *
 * <p>Drops the live-reload watch on this mod's server config before the
 * first test tick. Every config {@code set()} autosaves, and the watcher's
 * reload runs on its own thread: a reload whose file read straddles the
 * server thread's next set replaces the in-memory values with file content,
 * reverting whichever gate a test just flipped - the lost-update storm that
 * failed batches of unrelated tests on CI. A GameTest run only ever touches
 * config from the server thread, so removing the watch makes memory the
 * single writer; production keeps live reload because this class ships only
 * in the gametest source set.</p>
 */
@Mod.EventBusSubscriber(modid = AbilityCore.MOD_ID)
public final class GameTestServerFixes {

    private GameTestServerFixes() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        FileWatcher.defaultInstance().removeWatch(
                Paths.get("./world/serverconfig/ability_core-server.toml"));
    }
}
