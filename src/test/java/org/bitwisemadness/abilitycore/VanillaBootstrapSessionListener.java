package org.bitwisemadness.abilitycore;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * One-shot vanilla bootstrap for the unit-test suite (forge line only).
 *
 * <p>Forge 1.20.1's {@code ResourceKey.createRegistryKey} reads
 * {@code BuiltInRegistries.ROOT_REGISTRY_NAME}, whose class init builds real
 * {@code MappedRegistry} instances - and those refuse to construct before
 * {@link Bootstrap}'s bootstrapped flag is set ("Not bootstrapped"). The
 * neoforge line's moddev test runtime bootstraps for free; ForgeGradle does
 * not, so the suite runs {@link Bootstrap#bootStrap()} itself, once per
 * launcher session, before any test class loads.</p>
 *
 * <p>The run is wrapped: bootstrapping sets the flag first and then loads
 * every registry this suite needs, and only afterwards runs forge's network
 * init ({@code NetworkHooks.init()}) - which registers eventbus listeners
 * this headless classpath cannot serve, because {@code NetworkEvent} has no
 * public no-arg constructor for the listener list to instantiate. That tail
 * fails in every environment shaped like this one, everything before it has
 * already succeeded, and the suite never touches networking.</p>
 */
public final class VanillaBootstrapSessionListener implements LauncherSessionListener {

    private static boolean done;

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (done) {
            return;
        }
        SharedConstants.tryDetectVersion();
        try {
            Bootstrap.bootStrap();
        } catch (Throwable networkHooksUnusable) {
            // Documented in the class javadoc: the failing tail is forge
            // network init; the flag and every registry load precede it.
        }
        done = true;
    }
}
