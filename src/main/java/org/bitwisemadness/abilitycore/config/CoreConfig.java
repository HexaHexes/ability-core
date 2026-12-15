//? if neoforge {
package org.bitwisemadness.abilitycore.config;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.bitwisemadness.abilitycore.api.MasteryExclusions;

/**
 * Core's reference configuration (REQ-CFG-01/02, issue #9) - the small but
 * real SERVER + CLIENT pair that exercises the shared contract
 * ({@code docs/config.md}). Client-preference <em>keys</em> stay per-repo;
 * core ships the pattern and the helpers, not anybody's display settings.
 *
 * <p><b>SERVER</b> ({@code ability_core-server.toml}): auto-synced, the only
 * authority channel, per-world overridable via
 * {@code <world>/serverconfig/}. Core's server keys are its gameplay policy
 * - health-cost lethality, banned currencies, integral rounding, cooldown
 * persistence, the menu's undeclared-ability rule, the area-radius and
 * activation-rate ceilings - plus its two log modes (the once-per-key spam
 * guard shipped with REQ-CORE-07 AC5): operators debugging a stuck
 * activation switch it to {@code EVERY}, noisy servers to {@code OFF}.</p>
 *
 * <p><b>CLIENT</b> ({@code ability_core-client.toml}): display-only, never
 * synced, never policy. Core renders nothing itself; {@code playerNotices} is
 * the reference shape for the client half of the diagnostics contract - a
 * consumer that surfaces player-visible notices reads this flag (or its own
 * copy) client-side. Registering it from the common constructor is the
 * documented idiom: CLIENT specs simply never load on a dedicated server.</p>
 *
 * <p>Values are read <b>live</b> through {@link ModConfigSpec.ConfigValue#get()}
 * on every use - never cached - so a reload needs no re-derivation for core's
 * readers ({@code docs/config.md}, reload section). Reads go through
 * {@link ConfigDiagnostics#readOrDefault}, so an unreadable value falls back
 * loudly instead of failing an activation attempt.</p>
 */
public final class CoreConfig {

    /** The server key controlling eligibility refusal debug logging. */
    public static final String REFUSAL_LOG_KEY = "diagnostics.refusalLog";

    /** The client reference key for player-visible diagnostics notices. */
    public static final String PLAYER_NOTICES_KEY = "diagnostics.playerNotices";

    /** Server key: a health cost may reduce the caster to 0 (kill). */
    public static final String HEALTH_COSTS_CAN_KILL_KEY = "gameplay.healthCostsCanKill";

    /** Server key: resource ids whose costs are refused everywhere. */
    public static final String DISABLED_RESOURCES_KEY = "gameplay.disabledResources";

    /** Server key: how a fractional cost rounds against an integral pool. */
    public static final String INTEGRAL_COST_ROUNDING_KEY = "gameplay.integralCostRounding";

    /** Server key: persist core-tracked cooldowns across rejoins/restarts. */
    public static final String PERSIST_EXTERNAL_COOLDOWNS_KEY =
            "gameplay.persistExternalCooldowns";

    /** Server key: whether the menu lists abilities with no visibility rule. */
    public static final String UNDECLARED_ABILITIES_KEY = "menu.undeclaredAbilities";

    /** Server key: the largest client-proposed area radius accepted. */
    public static final String MAX_AREA_RADIUS_KEY = "targeting.maxAreaRadius";

    /** Server key: activations allowed per player per second (0 = none). */
    public static final String ACTIVATION_RATE_KEY = "network.activationRatePerSecond";

    /** Server key: how malformed activation payloads reach the log. */
    public static final String MALFORMED_PAYLOAD_LOG_KEY = "diagnostics.malformedPayloadLog";

    // --- mastery / experience policy (REQ-CORE-12) ---

    /** Server key: the mastery system master switch. */
    public static final String MASTERY_ENABLED_KEY = "mastery.enabled";

    /** Server key: global multiplier on every routed XP grant. */
    public static final String MASTERY_GAIN_MULTIPLIER_KEY = "mastery.globalGainMultiplier";

    /** Server key: XP for the first level step (curve fallback). */
    public static final String MASTERY_CURVE_BASE_KEY = "mastery.levelCurveBase";

    /** Server key: per-step growth of the XP curve (1 = linear). */
    public static final String MASTERY_CURVE_GROWTH_KEY = "mastery.levelCurveGrowth";

    /** Server key: the COST approach rate toward its asymptote. */
    public static final String MASTERY_COST_PER_LEVEL_KEY = "mastery.costReductionPerLevel";

    /** Server key: the cost-reduction asymptote (X). */
    public static final String MASTERY_MAX_COST_KEY = "mastery.maxCostReduction";

    /** Server key: the CAST_TIME approach rate toward its asymptote. */
    public static final String MASTERY_TIME_PER_LEVEL_KEY = "mastery.castTimeReductionPerLevel";

    /** Server key: the cast-time-reduction asymptote (Z). */
    public static final String MASTERY_MAX_TIME_KEY = "mastery.maxCastTimeReduction";

    /** Server key: the POWER approach rate toward its asymptote. */
    public static final String MASTERY_POWER_PER_LEVEL_KEY = "mastery.powerIncreasePerLevel";

    /** Server key: the power-bonus asymptote (Y). */
    public static final String MASTERY_MAX_POWER_KEY = "mastery.maxPowerIncrease";

    /** Server key: the DURATION approach rate toward its asymptote. */
    public static final String MASTERY_DURATION_PER_LEVEL_KEY = "mastery.durationIncreasePerLevel";

    /** Server key: the duration-bonus asymptote (A). */
    public static final String MASTERY_MAX_DURATION_KEY = "mastery.maxDurationIncrease";

    /** Server key: the RANGE approach rate toward its asymptote. */
    public static final String MASTERY_RANGE_PER_LEVEL_KEY = "mastery.rangeIncreasePerLevel";

    /** Server key: the range-bonus asymptote (A). */
    public static final String MASTERY_MAX_RANGE_KEY = "mastery.maxRangeIncrease";

    /** Server key: per-integration cap modes ({@code ns=soft|hard}, {@code *} default). */
    public static final String MASTERY_CAP_MODES_KEY = "mastery.capModes";

    /** Server key: XP factor for gains at/above a cap under SOFT mode. */
    public static final String MASTERY_SOFT_CAP_XP_FACTOR_KEY = "mastery.softCapXpFactor";

    /** Server key: ability ids excluded from the mastery system. */
    public static final String MASTERY_BLACKLIST_KEY = "mastery.blacklist";

    /**
     * How an ability's cap behaves (the owner's switch, per integration):
     * HARD stops the level at the ability's {@code maxLevel}; SOFT keeps
     * levels growing past it with reduced XP.
     */
    public enum CapMode {
        /** Levels grow past the cap; gains beyond it are reduced. */
        SOFT,
        /** The level stops at the cap (the classic hard ceiling). */
        HARD
    }

    /** Eligibility refusal debug-log modes (read live, see class javadoc). */
    public enum RefusalLogMode {
        /** Log the first refusal per key, suppress repeats (default, spam-safe). */
        ONCE_PER_KEY,
        /** Log every refusal - for debugging one stuck activation. */
        EVERY,
        /** Log nothing. */
        OFF
    }

    /** How a fractional cost rounds against an integral pool (hunger, XP). */
    public enum RoundingMode {
        /** Round up - never under-charge what the check approved (default). */
        CEIL,
        /** Round down - never over-charge a fractional cost. */
        FLOOR,
        /** Round to the nearest whole unit. */
        NEAREST
    }

    /** Whether the menu lists an ability that declared no visibility rule. */
    public enum UndeclaredVisibility {
        /** List it - the never-guess default (hiding would punish adopters). */
        VISIBLE,
        /** Hide it - a pack's choice for provider-bar-exclusive abilities. */
        HIDDEN
    }

    private static final ModConfigSpec.Builder SERVER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();

    /** How eligibility refusals reach the debug log (server-set, synced). */
    public static final ModConfigSpec.EnumValue<RefusalLogMode> REFUSAL_LOG =
            SERVER.comment("Eligibility refusal debug logging: once-per-key suppresses repeats "
                            + "(default), every logs each refusal, off logs none.")
                    .defineEnum(REFUSAL_LOG_KEY, RefusalLogMode.ONCE_PER_KEY);

    /** Client preference: surface diagnostics notices to the player. */
    public static final ModConfigSpec.BooleanValue PLAYER_NOTICES =
            CLIENT.comment("Show diagnostics notices (e.g. an invalid config value) in-game. "
                            + "Client preference only - never feeds a server decision.")
                    .define(PLAYER_NOTICES_KEY, true);

    // --- gameplay policy (server, auto-synced) ---

    /** Whether a health-priced ability may kill its caster (default yes). */
    public static final ModConfigSpec.BooleanValue HEALTH_COSTS_CAN_KILL =
            SERVER.comment("Whether a health cost may reduce the caster to 0 and kill them. "
                            + "Off = a payment that would reach 0 is refused as unaffordable "
                            + "instead; nothing is charged, nothing partial.")
                    .define(HEALTH_COSTS_CAN_KILL_KEY, true);

    /** Resource ids whose costs fail closed everywhere (pack-wide ban). */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_RESOURCES =
            SERVER.comment("Resource ids whose costs are refused everywhere, as if no provider "
                            + "had declared them (fail-closed, 'no provider'). Empty = none.")
                    .defineListAllowEmpty(DISABLED_RESOURCES_KEY, List.of(),
                            value -> value instanceof String text && !text.isBlank());

    /** Rounding applied to fractional costs on integral pools. */
    public static final ModConfigSpec.EnumValue<RoundingMode> INTEGRAL_COST_ROUNDING =
            SERVER.comment("How a fractional cost rounds against an integral pool (hunger, XP): "
                            + "ceil never under-charges (default), floor never over-charges, "
                            + "nearest rounds to the closest unit.")
                    .defineEnum(INTEGRAL_COST_ROUNDING_KEY, RoundingMode.CEIL);

    /** Whether core-tracked cooldowns survive a rejoin or restart. */
    public static final ModConfigSpec.BooleanValue PERSIST_EXTERNAL_COOLDOWNS =
            SERVER.comment("Persist core-tracked (EXTERNAL) cooldowns on the player, so "
                            + "rejoining or restarting a world does not reset them. Off = "
                            + "in-memory only (the shipped behaviour).")
                    .define(PERSIST_EXTERNAL_COOLDOWNS_KEY, false);

    /** Menu listing rule for abilities with no declared visibility handler. */
    public static final ModConfigSpec.EnumValue<UndeclaredVisibility> UNDECLARED_ABILITIES =
            SERVER.comment("Whether the ability menu lists an ability that declared no "
                            + "visibility rule: visible keeps the never-guess default, hidden "
                            + "lets a pack keep provider-bar-exclusive abilities out.")
                    .defineEnum(UNDECLARED_ABILITIES_KEY, UndeclaredVisibility.VISIBLE);

    /** The largest client-proposed area radius the server accepts. */
    public static final ModConfigSpec.DoubleValue MAX_AREA_RADIUS =
            SERVER.comment("The largest area-target radius a client may propose (blocks). A "
                            + "larger hint is refused as an invalid target; the spec's own "
                            + "range is the hard ceiling no value can exceed.")
                    .defineInRange(MAX_AREA_RADIUS_KEY, 64.0, 1.0, 4096.0);

    /** Activations one player may send per second (0 = unlimited). */
    public static final ModConfigSpec.IntValue ACTIVATION_RATE =
            SERVER.comment("Activation requests one player may send per second (0 = unlimited). "
                            + "Over the ceiling the extra payloads are dropped.")
                    .defineInRange(ACTIVATION_RATE_KEY, 0, 0, 1000);

    /** How malformed activation payloads reach the debug log. */
    public static final ModConfigSpec.EnumValue<RefusalLogMode> MALFORMED_PAYLOAD_LOG =
            SERVER.comment("Malformed activation payload logging (unknown id, bad source, "
                            + "unparseable target): once-per-key suppresses repeats (default), "
                            + "every logs each one, off logs none.")
                    .defineEnum(MALFORMED_PAYLOAD_LOG_KEY, RefusalLogMode.ONCE_PER_KEY);

    // --- mastery / experience policy (REQ-CORE-12, read live) ---

    /** The mastery system master switch (default on; off = fully inert). */
    public static final ModConfigSpec.BooleanValue MASTERY_ENABLED =
            SERVER.comment("Master switch for the experience/mastery system (REQ-CORE-12). "
                            + "Off = no awards, no storage writes, every effect multiplier 1.0.")
                    .define(MASTERY_ENABLED_KEY, true);

    /** Global multiplier on every routed XP grant (awardTo stays literal). */
    public static final ModConfigSpec.DoubleValue MASTERY_GAIN_MULTIPLIER =
            SERVER.comment("Global multiplier applied to every share-routed XP award "
                            + "(direct awardTo grants stay literal). 0 disables routed gains "
                            + "without disabling effects.")
                    .defineInRange(MASTERY_GAIN_MULTIPLIER_KEY, 1.0, 0.0, 100.0);

    /** XP for the first level step (the config fallback curve). */
    public static final ModConfigSpec.DoubleValue MASTERY_CURVE_BASE =
            SERVER.comment("XP required for the first level step; later steps cost "
                            + "base x growth^n (datapack level tables override this formula).")
                    .defineInRange(MASTERY_CURVE_BASE_KEY, 100.0, 1.0, 1.0e9);

    /** Per-step growth of the XP curve (1 = linear). */
    public static final ModConfigSpec.DoubleValue MASTERY_CURVE_GROWTH =
            SERVER.comment("Growth factor between level steps: 1 = flat steps (default "
                            + "curve shape is linear), above 1 = each level costs more.")
                    .defineInRange(MASTERY_CURVE_GROWTH_KEY, 1.15, 1.0, 10.0);

    /** The COST effect's approach rate toward its asymptote. */
    public static final ModConfigSpec.DoubleValue MASTERY_COST_PER_LEVEL =
            SERVER.comment("Default COST effect's approach rate: the reduction reaches "
                            + "maxCostReduction as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it as the level grows.")
                    .defineInRange(MASTERY_COST_PER_LEVEL_KEY, 0.005, 0.0, 1.0);

    /** The cost-reduction asymptote (always < 1 so a cost never hits 0). */
    public static final ModConfigSpec.DoubleValue MASTERY_MAX_COST =
            SERVER.comment("The cost-reduction ASYMPTOTE (the owner's X): the reduction "
                            + "nears but never reaches it (0.25 = a cost never drops "
                            + "below 75% of its nominal amount).")
                    .defineInRange(MASTERY_MAX_COST_KEY, 0.25, 0.0, 0.95);

    /** The CAST_TIME effect's approach rate toward its asymptote. */
    public static final ModConfigSpec.DoubleValue MASTERY_TIME_PER_LEVEL =
            SERVER.comment("Default CAST_TIME effect's approach rate: the reduction "
                            + "reaches maxCastTimeReduction as max x (1 - e^(-rate x "
                            + "level)) - asymptotic, never crossing it.")
                    .defineInRange(MASTERY_TIME_PER_LEVEL_KEY, 0.005, 0.0, 1.0);

    /** The cast-time-reduction asymptote (the owner's Z). */
    public static final ModConfigSpec.DoubleValue MASTERY_MAX_TIME =
            SERVER.comment("The cast-time-reduction ASYMPTOTE (the owner's Z): nears but "
                            + "never reaches it (0.25 = a cast never drops below 75% of "
                            + "its nominal time).")
                    .defineInRange(MASTERY_MAX_TIME_KEY, 0.25, 0.0, 0.95);

    /** The POWER effect's approach rate toward its asymptote. */
    public static final ModConfigSpec.DoubleValue MASTERY_POWER_PER_LEVEL =
            SERVER.comment("Default POWER effect's approach rate: the bonus reaches "
                            + "maxPowerIncrease as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it.")
                    .defineInRange(MASTERY_POWER_PER_LEVEL_KEY, 0.01, 0.0, 10.0);

    /** The power-bonus asymptote (the owner's Y). */
    public static final ModConfigSpec.DoubleValue MASTERY_MAX_POWER =
            SERVER.comment("The power-bonus ASYMPTOTE (the owner's Y): nears but never "
                            + "reaches it (0.5 = at most +50%, approached forever).")
                    .defineInRange(MASTERY_MAX_POWER_KEY, 0.5, 0.0, 1000.0);

    /** The DURATION effect's approach rate toward its asymptote. */
    public static final ModConfigSpec.DoubleValue MASTERY_DURATION_PER_LEVEL =
            SERVER.comment("Default DURATION effect's approach rate: the bonus reaches "
                            + "maxDurationIncrease as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it.")
                    .defineInRange(MASTERY_DURATION_PER_LEVEL_KEY, 0.01, 0.0, 10.0);

    /** The duration-bonus asymptote (the owner's A). */
    public static final ModConfigSpec.DoubleValue MASTERY_MAX_DURATION =
            SERVER.comment("The duration-bonus ASYMPTOTE (the owner's A): nears but never "
                            + "reaches it (0.5 = at most +50%, approached forever).")
                    .defineInRange(MASTERY_MAX_DURATION_KEY, 0.5, 0.0, 1000.0);

    /** The RANGE effect's approach rate toward its asymptote. */
    public static final ModConfigSpec.DoubleValue MASTERY_RANGE_PER_LEVEL =
            SERVER.comment("Default RANGE effect's approach rate: the bonus reaches "
                            + "maxRangeIncrease as max x (1 - e^(-rate x level)) - "
                            + "0.05 sits at ~99% of the cap by level 100 (the owner's "
                            + "25%-at-100 default), asymptotic, never crossing it.")
                    .defineInRange(MASTERY_RANGE_PER_LEVEL_KEY, 0.05, 0.0, 10.0);

    /** The range-bonus asymptote (the owner's 25%). */
    public static final ModConfigSpec.DoubleValue MASTERY_MAX_RANGE =
            SERVER.comment("The range-bonus ASYMPTOTE (the owner's 25%): nears but never "
                            + "reaches it (0.25 = at most +25%, approached forever).")
                    .defineInRange(MASTERY_MAX_RANGE_KEY, 0.25, 0.0, 1000.0);

    /** Per-integration cap modes: {@code namespace=soft|hard} entries, {@code *} the default. */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> MASTERY_CAP_MODES =
            SERVER.comment("Per-integration mastery cap modes: entries of "
                            + "'namespace=soft' or 'namespace=hard' (the namespace of the "
                            + "ability's id, e.g. irons_spellbooks=hard); '*' sets the "
                            + "default. HARD stops the level at the ability's cap, SOFT "
                            + "keeps levels growing past it with reduced XP.")
                    .defineListAllowEmpty(MASTERY_CAP_MODES_KEY, List.of("*=soft"),
                            value -> value instanceof String entry
                                    && (entry.endsWith("=soft") || entry.endsWith("=hard")));

    /** The XP factor for SOFT-mode gains at/above the cap (0.5 = half). */
    public static final ModConfigSpec.DoubleValue MASTERY_SOFT_CAP_XP_FACTOR =
            SERVER.comment("XP factor applied to gains while an ability sits at or above "
                            + "its cap under SOFT mode (0.5 = half rate beyond the cap).")
                    .defineInRange(MASTERY_SOFT_CAP_XP_FACTOR_KEY, 0.5, 0.0, 1.0);

    /** Ability ids excluded from the mastery system (the owner's blacklist). */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> MASTERY_BLACKLIST =
            SERVER.comment("Ability ids excluded from the mastery system "
                            + "(namespace:path, e.g. tensura:flight): a listed id behaves "
                            + "as if never declared - no XP is awarded, effect multipliers "
                            + "stay inert, and the mastery query answer carries no entry. "
                            + "Read live, so a reload applies to the next read.")
                    .defineListAllowEmpty(MASTERY_BLACKLIST_KEY, List.of(),
                            value -> value instanceof String entry && !entry.isBlank());

    /** Core's SERVER spec - reference registration for the shared contract. */
    public static final ModConfigSpec SERVER_SPEC = SERVER.build();

    /** Core's CLIENT spec - reference registration for the shared contract. */
    public static final ModConfigSpec CLIENT_SPEC = CLIENT.build();

    private CoreConfig() {
    }

    /**
     * The refusal-log mode as core's readers see it: read live and normalized
     * through the diagnostics helper, so it is reload-aware (the next refusal
     * after a {@code ModConfigEvent.Reloading} uses the new value) and never
     * throws. The value supplier counts as the AC4 re-derivation demonstration.
     */
    public static RefusalLogMode refusalLogMode() {
        return ConfigDiagnostics.readOrDefault(REFUSAL_LOG_KEY, () -> REFUSAL_LOG.get(),
                RefusalLogMode.ONCE_PER_KEY);
    }

    /** Whether a health cost may kill: read live, default yes. */
    public static boolean healthCostsCanKill() {
        return ConfigDiagnostics.readOrDefault(HEALTH_COSTS_CAN_KILL_KEY,
                () -> HEALTH_COSTS_CAN_KILL.get(), true);
    }

    /**
     * The resource ids a pack has banned: read live as the declared list
     * (never cached), empty when none - the caller treats a member
     * exactly like an absent provider (fail-closed refusal).
     */
    public static List<String> disabledResources() {
        List<? extends String> read = ConfigDiagnostics.readOrDefault(DISABLED_RESOURCES_KEY,
                () -> DISABLED_RESOURCES.get(), List.of());
        return List.copyOf(read);
    }

    /** Whether an id is banned by {@link #disabledResources()} (live). */
    public static boolean resourceDisabled(String resourceId) {
        return resourceId != null && disabledResources().contains(resourceId);
    }

    /** The integral-cost rounding policy: read live, default {@code ceil}. */
    public static RoundingMode integralCostRounding() {
        return ConfigDiagnostics.readOrDefault(INTEGRAL_COST_ROUNDING_KEY,
                () -> INTEGRAL_COST_ROUNDING.get(), RoundingMode.CEIL);
    }

    /** Whether core-tracked cooldowns persist: read live, default off. */
    public static boolean persistExternalCooldowns() {
        return ConfigDiagnostics.readOrDefault(PERSIST_EXTERNAL_COOLDOWNS_KEY,
                () -> PERSIST_EXTERNAL_COOLDOWNS.get(), false);
    }

    /** The menu's undeclared-ability rule: read live, default visible. */
    public static UndeclaredVisibility undeclaredAbilities() {
        return ConfigDiagnostics.readOrDefault(UNDECLARED_ABILITIES_KEY,
                () -> UNDECLARED_ABILITIES.get(), UndeclaredVisibility.VISIBLE);
    }

    /** The area-radius ceiling: read live, default 64 blocks. */
    public static double maxAreaRadius() {
        return ConfigDiagnostics.readOrDefault(MAX_AREA_RADIUS_KEY,
                () -> MAX_AREA_RADIUS.get(), 64.0);
    }

    /** The per-player activation ceiling: read live, 0 = unlimited. */
    public static int activationRatePerSecond() {
        return ConfigDiagnostics.readOrDefault(ACTIVATION_RATE_KEY,
                () -> ACTIVATION_RATE.get(), 0);
    }

    /** The malformed-payload log mode: read live, default once-per-key. */
    public static RefusalLogMode malformedPayloadLog() {
        return ConfigDiagnostics.readOrDefault(MALFORMED_PAYLOAD_LOG_KEY,
                () -> MALFORMED_PAYLOAD_LOG.get(), RefusalLogMode.ONCE_PER_KEY);
    }

    // --- mastery readers (REQ-CORE-12; all live, all default-safe) ---

    /** Whether the mastery system runs at all: read live, default on. */
    public static boolean masteryEnabled() {
        return ConfigDiagnostics.readOrDefault(MASTERY_ENABLED_KEY,
                () -> MASTERY_ENABLED.get(), true);
    }

    /** The global routed-gain multiplier: read live, default 1.0. */
    public static double masteryGlobalGainMultiplier() {
        return ConfigDiagnostics.readOrDefault(MASTERY_GAIN_MULTIPLIER_KEY,
                () -> MASTERY_GAIN_MULTIPLIER.get(), 1.0);
    }

    /** The SOFT-cap XP factor: read live, default 0.5. */
    public static double masterySoftCapXpFactor() {
        return ConfigDiagnostics.readOrDefault(MASTERY_SOFT_CAP_XP_FACTOR_KEY,
                () -> MASTERY_SOFT_CAP_XP_FACTOR.get(), 0.5);
    }

    /**
     * Whether an ability is blacklisted from the mastery system (the
     * owner's switch): read live, default empty - a listed id behaves
     * as if never declared at every award, effect and query read. The
     * answer is the union of the config entries and the domain defaults
     * {@link MasteryExclusions} carries (core's config default can never
     * name another mod's ids).
     *
     * @param id the ability id to test (null never matches)
     * @return true when the id is listed or domain-excluded
     */
    public static boolean masteryBlacklisted(ResourceLocation id) {
        if (id == null) {
            return false;
        }
        if (MasteryExclusions.excluded(id)) {
            return true;
        }
        List<? extends String> entries = ConfigDiagnostics.readOrDefault(
                MASTERY_BLACKLIST_KEY, () -> MASTERY_BLACKLIST.get(), List.of());
        String key = id.toString();
        for (String entry : entries) {
            if (entry.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The cap mode for one ability id: an exact {@code namespace=mode}
     * entry wins, else the {@code *} default, else SOFT (the shipped
     * default). Read live so a config reload applies to the next award
     * and the next query.
     */
    public static CapMode masteryCapMode(ResourceLocation id) {
        List<? extends String> entries = ConfigDiagnostics.readOrDefault(
                MASTERY_CAP_MODES_KEY, () -> MASTERY_CAP_MODES.get(), List.of("*=soft"));
        return capModeFrom(entries, id == null ? "" : id.getNamespace());
    }

    /**
     * The pure mode lookup (fixtures pin this without a config): exact
     * namespace match, then the wildcard, then SOFT.
     *
     * @param entries validated {@code ns=mode} entries (may be empty)
     * @param namespace the ability id's namespace
     * @return the mode that applies
     */
    static CapMode capModeFrom(List<? extends String> entries, String namespace) {
        CapMode wildcard = CapMode.SOFT;
        for (String entry : entries) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue; // the validator's shape; never crash on a bad file
            }
            String scope = entry.substring(0, split);
            CapMode mode = "hard".equals(entry.substring(split + 1))
                    ? CapMode.HARD : CapMode.SOFT;
            if (namespace.equals(scope)) {
                return mode;
            }
            if ("*".equals(scope)) {
                wildcard = mode;
            }
        }
        return wildcard;
    }

    /** The curve's first-step XP: read live, default 100. */
    public static double masteryLevelCurveBase() {
        return ConfigDiagnostics.readOrDefault(MASTERY_CURVE_BASE_KEY,
                () -> MASTERY_CURVE_BASE.get(), 100.0);
    }

    /** The curve's growth factor: read live, default 1.15. */
    public static double masteryLevelCurveGrowth() {
        return ConfigDiagnostics.readOrDefault(MASTERY_CURVE_GROWTH_KEY,
                () -> MASTERY_CURVE_GROWTH.get(), 1.15);
    }

    /** Default cost reduction per level: read live, default 0.005. */
    public static double masteryCostReductionPerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_COST_PER_LEVEL_KEY,
                () -> MASTERY_COST_PER_LEVEL.get(), 0.005);
    }

    /** Default cost reduction cap: read live, default 0.25. */
    public static double masteryMaxCostReduction() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_COST_KEY,
                () -> MASTERY_MAX_COST.get(), 0.25);
    }

    /** Default cast-time reduction per level: read live, default 0.005. */
    public static double masteryCastTimeReductionPerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_TIME_PER_LEVEL_KEY,
                () -> MASTERY_TIME_PER_LEVEL.get(), 0.005);
    }

    /** Default cast-time reduction cap: read live, default 0.25. */
    public static double masteryMaxCastTimeReduction() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_TIME_KEY,
                () -> MASTERY_MAX_TIME.get(), 0.25);
    }

    /** Default power increase per level: read live, default 0.01. */
    public static double masteryPowerIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_POWER_PER_LEVEL_KEY,
                () -> MASTERY_POWER_PER_LEVEL.get(), 0.01);
    }

    /** Default power increase cap: read live, default 0.5. */
    public static double masteryMaxPowerIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_POWER_KEY,
                () -> MASTERY_MAX_POWER.get(), 0.5);
    }

    /** Default duration increase per level: read live, default 0.01. */
    public static double masteryDurationIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_DURATION_PER_LEVEL_KEY,
                () -> MASTERY_DURATION_PER_LEVEL.get(), 0.01);
    }

    /** Default duration increase cap: read live, default 0.5. */
    public static double masteryMaxDurationIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_DURATION_KEY,
                () -> MASTERY_MAX_DURATION.get(), 0.5);
    }

    /** Default range increase per level: read live, default 0.05. */
    public static double masteryRangeIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_RANGE_PER_LEVEL_KEY,
                () -> MASTERY_RANGE_PER_LEVEL.get(), 0.05);
    }

    /** Default range increase cap: read live, default 0.25. */
    public static double masteryMaxRangeIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_RANGE_KEY,
                () -> MASTERY_MAX_RANGE.get(), 0.25);
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.config;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import org.bitwisemadness.abilitycore.api.MasteryExclusions;

/^*
 * Core's reference configuration (REQ-CFG-01/02, issue #9) - the small but
 * real SERVER + CLIENT pair that exercises the shared contract
 * ({@code docs/config.md}). Client-preference <em>keys</em> stay per-repo;
 * core ships the pattern and the helpers, not anybody's display settings.
 *
 * <p><b>SERVER</b> ({@code ability_core-server.toml}): auto-synced, the only
 * authority channel, per-world overridable via
 * {@code <world>/serverconfig/}. Core's server keys are its gameplay policy
 * - health-cost lethality, banned currencies, integral rounding, cooldown
 * persistence, the menu's undeclared-ability rule, the area-radius and
 * activation-rate ceilings - plus its two log modes (the once-per-key spam
 * guard shipped with REQ-CORE-07 AC5): operators debugging a stuck
 * activation switch it to {@code EVERY}, noisy servers to {@code OFF}.</p>
 *
 * <p><b>CLIENT</b> ({@code ability_core-client.toml}): display-only, never
 * synced, never policy. Core renders nothing itself; {@code playerNotices} is
 * the reference shape for the client half of the diagnostics contract - a
 * consumer that surfaces player-visible notices reads this flag (or its own
 * copy) client-side. Registering it from the common constructor is the
 * documented idiom: CLIENT specs simply never load on a dedicated server.</p>
 *
 * <p>Values are read <b>live</b> through {@link ForgeConfigSpec.ConfigValue#get()}
 * on every use - never cached - so a reload needs no re-derivation for core's
 * readers ({@code docs/config.md}, reload section). Reads go through
 * {@link ConfigDiagnostics#readOrDefault}, so an unreadable value falls back
 * loudly instead of failing an activation attempt.</p>
 ^/
public final class CoreConfig {

    /^* The server key controlling eligibility refusal debug logging. ^/
    public static final String REFUSAL_LOG_KEY = "diagnostics.refusalLog";

    /^* The client reference key for player-visible diagnostics notices. ^/
    public static final String PLAYER_NOTICES_KEY = "diagnostics.playerNotices";

    /^* Server key: a health cost may reduce the caster to 0 (kill). ^/
    public static final String HEALTH_COSTS_CAN_KILL_KEY = "gameplay.healthCostsCanKill";

    /^* Server key: resource ids whose costs are refused everywhere. ^/
    public static final String DISABLED_RESOURCES_KEY = "gameplay.disabledResources";

    /^* Server key: how a fractional cost rounds against an integral pool. ^/
    public static final String INTEGRAL_COST_ROUNDING_KEY = "gameplay.integralCostRounding";

    /^* Server key: persist core-tracked cooldowns across rejoins/restarts. ^/
    public static final String PERSIST_EXTERNAL_COOLDOWNS_KEY =
            "gameplay.persistExternalCooldowns";

    /^* Server key: whether the menu lists abilities with no visibility rule. ^/
    public static final String UNDECLARED_ABILITIES_KEY = "menu.undeclaredAbilities";

    /^* Server key: the largest client-proposed area radius accepted. ^/
    public static final String MAX_AREA_RADIUS_KEY = "targeting.maxAreaRadius";

    /^* Server key: activations allowed per player per second (0 = none). ^/
    public static final String ACTIVATION_RATE_KEY = "network.activationRatePerSecond";

    /^* Server key: how malformed activation payloads reach the log. ^/
    public static final String MALFORMED_PAYLOAD_LOG_KEY = "diagnostics.malformedPayloadLog";

    // --- mastery / experience policy (REQ-CORE-12) ---

    /^* Server key: the mastery system master switch. ^/
    public static final String MASTERY_ENABLED_KEY = "mastery.enabled";

    /^* Server key: global multiplier on every routed XP grant. ^/
    public static final String MASTERY_GAIN_MULTIPLIER_KEY = "mastery.globalGainMultiplier";

    /^* Server key: XP for the first level step (curve fallback). ^/
    public static final String MASTERY_CURVE_BASE_KEY = "mastery.levelCurveBase";

    /^* Server key: per-step growth of the XP curve (1 = linear). ^/
    public static final String MASTERY_CURVE_GROWTH_KEY = "mastery.levelCurveGrowth";

    /^* Server key: the COST approach rate toward its asymptote. ^/
    public static final String MASTERY_COST_PER_LEVEL_KEY = "mastery.costReductionPerLevel";

    /^* Server key: the cost-reduction asymptote (X). ^/
    public static final String MASTERY_MAX_COST_KEY = "mastery.maxCostReduction";

    /^* Server key: the CAST_TIME approach rate toward its asymptote. ^/
    public static final String MASTERY_TIME_PER_LEVEL_KEY = "mastery.castTimeReductionPerLevel";

    /^* Server key: the cast-time-reduction asymptote (Z). ^/
    public static final String MASTERY_MAX_TIME_KEY = "mastery.maxCastTimeReduction";

    /^* Server key: the POWER approach rate toward its asymptote. ^/
    public static final String MASTERY_POWER_PER_LEVEL_KEY = "mastery.powerIncreasePerLevel";

    /^* Server key: the power-bonus asymptote (Y). ^/
    public static final String MASTERY_MAX_POWER_KEY = "mastery.maxPowerIncrease";

    /^* Server key: the DURATION approach rate toward its asymptote. ^/
    public static final String MASTERY_DURATION_PER_LEVEL_KEY = "mastery.durationIncreasePerLevel";

    /^* Server key: the duration-bonus asymptote (A). ^/
    public static final String MASTERY_MAX_DURATION_KEY = "mastery.maxDurationIncrease";

    /^* Server key: the RANGE approach rate toward its asymptote. ^/
    public static final String MASTERY_RANGE_PER_LEVEL_KEY = "mastery.rangeIncreasePerLevel";

    /^* Server key: the range-bonus asymptote (A). ^/
    public static final String MASTERY_MAX_RANGE_KEY = "mastery.maxRangeIncrease";

    /^* Server key: per-integration cap modes ({@code ns=soft|hard}, {@code *} default). ^/
    public static final String MASTERY_CAP_MODES_KEY = "mastery.capModes";

    /^* Server key: XP factor for gains at/above a cap under SOFT mode. ^/
    public static final String MASTERY_SOFT_CAP_XP_FACTOR_KEY = "mastery.softCapXpFactor";

    /^* Server key: ability ids excluded from the mastery system. ^/
    public static final String MASTERY_BLACKLIST_KEY = "mastery.blacklist";

    /^*
     * How an ability's cap behaves (the owner's switch, per integration):
     * HARD stops the level at the ability's {@code maxLevel}; SOFT keeps
     * levels growing past it with reduced XP.
     ^/
    public enum CapMode {
        /^* Levels grow past the cap; gains beyond it are reduced. ^/
        SOFT,
        /^* The level stops at the cap (the classic hard ceiling). ^/
        HARD
    }

    /^* Eligibility refusal debug-log modes (read live, see class javadoc). ^/
    public enum RefusalLogMode {
        /^* Log the first refusal per key, suppress repeats (default, spam-safe). ^/
        ONCE_PER_KEY,
        /^* Log every refusal - for debugging one stuck activation. ^/
        EVERY,
        /^* Log nothing. ^/
        OFF
    }

    /^* How a fractional cost rounds against an integral pool (hunger, XP). ^/
    public enum RoundingMode {
        /^* Round up - never under-charge what the check approved (default). ^/
        CEIL,
        /^* Round down - never over-charge a fractional cost. ^/
        FLOOR,
        /^* Round to the nearest whole unit. ^/
        NEAREST
    }

    /^* Whether the menu lists an ability that declared no visibility rule. ^/
    public enum UndeclaredVisibility {
        /^* List it - the never-guess default (hiding would punish adopters). ^/
        VISIBLE,
        /^* Hide it - a pack's choice for provider-bar-exclusive abilities. ^/
        HIDDEN
    }

    private static final ForgeConfigSpec.Builder SERVER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder CLIENT = new ForgeConfigSpec.Builder();

    /^* How eligibility refusals reach the debug log (server-set, synced). ^/
    public static final ForgeConfigSpec.EnumValue<RefusalLogMode> REFUSAL_LOG =
            SERVER.comment("Eligibility refusal debug logging: once-per-key suppresses repeats "
                            + "(default), every logs each refusal, off logs none.")
                    .defineEnum(REFUSAL_LOG_KEY, RefusalLogMode.ONCE_PER_KEY);

    /^* Client preference: surface diagnostics notices to the player. ^/
    public static final ForgeConfigSpec.BooleanValue PLAYER_NOTICES =
            CLIENT.comment("Show diagnostics notices (e.g. an invalid config value) in-game. "
                            + "Client preference only - never feeds a server decision.")
                    .define(PLAYER_NOTICES_KEY, true);

    // --- gameplay policy (server, auto-synced) ---

    /^* Whether a health-priced ability may kill its caster (default yes). ^/
    public static final ForgeConfigSpec.BooleanValue HEALTH_COSTS_CAN_KILL =
            SERVER.comment("Whether a health cost may reduce the caster to 0 and kill them. "
                            + "Off = a payment that would reach 0 is refused as unaffordable "
                            + "instead; nothing is charged, nothing partial.")
                    .define(HEALTH_COSTS_CAN_KILL_KEY, true);

    /^* Resource ids whose costs fail closed everywhere (pack-wide ban). ^/
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_RESOURCES =
            SERVER.comment("Resource ids whose costs are refused everywhere, as if no provider "
                            + "had declared them (fail-closed, 'no provider'). Empty = none.")
                    .defineListAllowEmpty(DISABLED_RESOURCES_KEY, List.of(),
                            value -> value instanceof String text && !text.isBlank());

    /^* Rounding applied to fractional costs on integral pools. ^/
    public static final ForgeConfigSpec.EnumValue<RoundingMode> INTEGRAL_COST_ROUNDING =
            SERVER.comment("How a fractional cost rounds against an integral pool (hunger, XP): "
                            + "ceil never under-charges (default), floor never over-charges, "
                            + "nearest rounds to the closest unit.")
                    .defineEnum(INTEGRAL_COST_ROUNDING_KEY, RoundingMode.CEIL);

    /^* Whether core-tracked cooldowns survive a rejoin or restart. ^/
    public static final ForgeConfigSpec.BooleanValue PERSIST_EXTERNAL_COOLDOWNS =
            SERVER.comment("Persist core-tracked (EXTERNAL) cooldowns on the player, so "
                            + "rejoining or restarting a world does not reset them. Off = "
                            + "in-memory only (the shipped behaviour).")
                    .define(PERSIST_EXTERNAL_COOLDOWNS_KEY, false);

    /^* Menu listing rule for abilities with no declared visibility handler. ^/
    public static final ForgeConfigSpec.EnumValue<UndeclaredVisibility> UNDECLARED_ABILITIES =
            SERVER.comment("Whether the ability menu lists an ability that declared no "
                            + "visibility rule: visible keeps the never-guess default, hidden "
                            + "lets a pack keep provider-bar-exclusive abilities out.")
                    .defineEnum(UNDECLARED_ABILITIES_KEY, UndeclaredVisibility.VISIBLE);

    /^* The largest client-proposed area radius the server accepts. ^/
    public static final ForgeConfigSpec.DoubleValue MAX_AREA_RADIUS =
            SERVER.comment("The largest area-target radius a client may propose (blocks). A "
                            + "larger hint is refused as an invalid target; the spec's own "
                            + "range is the hard ceiling no value can exceed.")
                    .defineInRange(MAX_AREA_RADIUS_KEY, 64.0, 1.0, 4096.0);

    /^* Activations one player may send per second (0 = unlimited). ^/
    public static final ForgeConfigSpec.IntValue ACTIVATION_RATE =
            SERVER.comment("Activation requests one player may send per second (0 = unlimited). "
                            + "Over the ceiling the extra payloads are dropped.")
                    .defineInRange(ACTIVATION_RATE_KEY, 0, 0, 1000);

    /^* How malformed activation payloads reach the debug log. ^/
    public static final ForgeConfigSpec.EnumValue<RefusalLogMode> MALFORMED_PAYLOAD_LOG =
            SERVER.comment("Malformed activation payload logging (unknown id, bad source, "
                            + "unparseable target): once-per-key suppresses repeats (default), "
                            + "every logs each one, off logs none.")
                    .defineEnum(MALFORMED_PAYLOAD_LOG_KEY, RefusalLogMode.ONCE_PER_KEY);

    // --- mastery / experience policy (REQ-CORE-12, read live) ---

    /^* The mastery system master switch (default on; off = fully inert). ^/
    public static final ForgeConfigSpec.BooleanValue MASTERY_ENABLED =
            SERVER.comment("Master switch for the experience/mastery system (REQ-CORE-12). "
                            + "Off = no awards, no storage writes, every effect multiplier 1.0.")
                    .define(MASTERY_ENABLED_KEY, true);

    /^* Global multiplier on every routed XP grant (awardTo stays literal). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_GAIN_MULTIPLIER =
            SERVER.comment("Global multiplier applied to every share-routed XP award "
                            + "(direct awardTo grants stay literal). 0 disables routed gains "
                            + "without disabling effects.")
                    .defineInRange(MASTERY_GAIN_MULTIPLIER_KEY, 1.0, 0.0, 100.0);

    /^* XP for the first level step (the config fallback curve). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_CURVE_BASE =
            SERVER.comment("XP required for the first level step; later steps cost "
                            + "base x growth^n (datapack level tables override this formula).")
                    .defineInRange(MASTERY_CURVE_BASE_KEY, 100.0, 1.0, 1.0e9);

    /^* Per-step growth of the XP curve (1 = linear). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_CURVE_GROWTH =
            SERVER.comment("Growth factor between level steps: 1 = flat steps (default "
                            + "curve shape is linear), above 1 = each level costs more.")
                    .defineInRange(MASTERY_CURVE_GROWTH_KEY, 1.15, 1.0, 10.0);

    /^* The COST effect's approach rate toward its asymptote. ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_COST_PER_LEVEL =
            SERVER.comment("Default COST effect's approach rate: the reduction reaches "
                            + "maxCostReduction as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it as the level grows.")
                    .defineInRange(MASTERY_COST_PER_LEVEL_KEY, 0.005, 0.0, 1.0);

    /^* The cost-reduction asymptote (always < 1 so a cost never hits 0). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_MAX_COST =
            SERVER.comment("The cost-reduction ASYMPTOTE (the owner's X): the reduction "
                            + "nears but never reaches it (0.25 = a cost never drops "
                            + "below 75% of its nominal amount).")
                    .defineInRange(MASTERY_MAX_COST_KEY, 0.25, 0.0, 0.95);

    /^* The CAST_TIME effect's approach rate toward its asymptote. ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_TIME_PER_LEVEL =
            SERVER.comment("Default CAST_TIME effect's approach rate: the reduction "
                            + "reaches maxCastTimeReduction as max x (1 - e^(-rate x "
                            + "level)) - asymptotic, never crossing it.")
                    .defineInRange(MASTERY_TIME_PER_LEVEL_KEY, 0.005, 0.0, 1.0);

    /^* The cast-time-reduction asymptote (the owner's Z). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_MAX_TIME =
            SERVER.comment("The cast-time-reduction ASYMPTOTE (the owner's Z): nears but "
                            + "never reaches it (0.25 = a cast never drops below 75% of "
                            + "its nominal time).")
                    .defineInRange(MASTERY_MAX_TIME_KEY, 0.25, 0.0, 0.95);

    /^* The POWER effect's approach rate toward its asymptote. ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_POWER_PER_LEVEL =
            SERVER.comment("Default POWER effect's approach rate: the bonus reaches "
                            + "maxPowerIncrease as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it.")
                    .defineInRange(MASTERY_POWER_PER_LEVEL_KEY, 0.01, 0.0, 10.0);

    /^* The power-bonus asymptote (the owner's Y). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_MAX_POWER =
            SERVER.comment("The power-bonus ASYMPTOTE (the owner's Y): nears but never "
                            + "reaches it (0.5 = at most +50%, approached forever).")
                    .defineInRange(MASTERY_MAX_POWER_KEY, 0.5, 0.0, 1000.0);

    /^* The DURATION effect's approach rate toward its asymptote. ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_DURATION_PER_LEVEL =
            SERVER.comment("Default DURATION effect's approach rate: the bonus reaches "
                            + "maxDurationIncrease as max x (1 - e^(-rate x level)) - "
                            + "asymptotic, never crossing it.")
                    .defineInRange(MASTERY_DURATION_PER_LEVEL_KEY, 0.01, 0.0, 10.0);

    /^* The duration-bonus asymptote (the owner's A). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_MAX_DURATION =
            SERVER.comment("The duration-bonus ASYMPTOTE (the owner's A): nears but never "
                            + "reaches it (0.5 = at most +50%, approached forever).")
                    .defineInRange(MASTERY_MAX_DURATION_KEY, 0.5, 0.0, 1000.0);

    /^* The RANGE effect's approach rate toward its asymptote. ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_RANGE_PER_LEVEL =
            SERVER.comment("Default RANGE effect's approach rate: the bonus reaches "
                            + "maxRangeIncrease as max x (1 - e^(-rate x level)) - "
                            + "0.05 sits at ~99% of the cap by level 100 (the owner's "
                            + "25%-at-100 default), asymptotic, never crossing it.")
                    .defineInRange(MASTERY_RANGE_PER_LEVEL_KEY, 0.05, 0.0, 10.0);

    /^* The range-bonus asymptote (the owner's 25%). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_MAX_RANGE =
            SERVER.comment("The range-bonus ASYMPTOTE (the owner's 25%): nears but never "
                            + "reaches it (0.25 = at most +25%, approached forever).")
                    .defineInRange(MASTERY_MAX_RANGE_KEY, 0.25, 0.0, 1000.0);

    /^* Per-integration cap modes: {@code namespace=soft|hard} entries, {@code *} the default. ^/
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MASTERY_CAP_MODES =
            SERVER.comment("Per-integration mastery cap modes: entries of "
                            + "'namespace=soft' or 'namespace=hard' (the namespace of the "
                            + "ability's id, e.g. irons_spellbooks=hard); '*' sets the "
                            + "default. HARD stops the level at the ability's cap, SOFT "
                            + "keeps levels growing past it with reduced XP.")
                    .defineListAllowEmpty(MASTERY_CAP_MODES_KEY, List.of("*=soft"),
                            value -> value instanceof String entry
                                    && (entry.endsWith("=soft") || entry.endsWith("=hard")));

    /^* The XP factor for SOFT-mode gains at/above the cap (0.5 = half). ^/
    public static final ForgeConfigSpec.DoubleValue MASTERY_SOFT_CAP_XP_FACTOR =
            SERVER.comment("XP factor applied to gains while an ability sits at or above "
                            + "its cap under SOFT mode (0.5 = half rate beyond the cap).")
                    .defineInRange(MASTERY_SOFT_CAP_XP_FACTOR_KEY, 0.5, 0.0, 1.0);

    /^* Ability ids excluded from the mastery system (the owner's blacklist). ^/
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MASTERY_BLACKLIST =
            SERVER.comment("Ability ids excluded from the mastery system "
                            + "(namespace:path, e.g. tensura:flight): a listed id behaves "
                            + "as if never declared - no XP is awarded, effect multipliers "
                            + "stay inert, and the mastery query answer carries no entry. "
                            + "Read live, so a reload applies to the next read.")
                    .defineListAllowEmpty(MASTERY_BLACKLIST_KEY, List.of(),
                            value -> value instanceof String entry && !entry.isBlank());

    /^* Core's SERVER spec - reference registration for the shared contract. ^/
    public static final ForgeConfigSpec SERVER_SPEC = SERVER.build();

    /^* Core's CLIENT spec - reference registration for the shared contract. ^/
    public static final ForgeConfigSpec CLIENT_SPEC = CLIENT.build();

    private CoreConfig() {
    }

    /^*
     * The refusal-log mode as core's readers see it: read live and normalized
     * through the diagnostics helper, so it is reload-aware (the next refusal
     * after a {@code ModConfigEvent.Reloading} uses the new value) and never
     * throws. The value supplier counts as the AC4 re-derivation demonstration.
     ^/
    public static RefusalLogMode refusalLogMode() {
        return ConfigDiagnostics.readOrDefault(REFUSAL_LOG_KEY, () -> REFUSAL_LOG.get(),
                RefusalLogMode.ONCE_PER_KEY);
    }

    /^* Whether a health cost may kill: read live, default yes. ^/
    public static boolean healthCostsCanKill() {
        return ConfigDiagnostics.readOrDefault(HEALTH_COSTS_CAN_KILL_KEY,
                () -> HEALTH_COSTS_CAN_KILL.get(), true);
    }

    /^*
     * The resource ids a pack has banned: read live as the declared list
     * (never cached), empty when none - the caller treats a member
     * exactly like an absent provider (fail-closed refusal).
     ^/
    public static List<String> disabledResources() {
        List<? extends String> read = ConfigDiagnostics.readOrDefault(DISABLED_RESOURCES_KEY,
                () -> DISABLED_RESOURCES.get(), List.of());
        return List.copyOf(read);
    }

    /^* Whether an id is banned by {@link #disabledResources()} (live). ^/
    public static boolean resourceDisabled(String resourceId) {
        return resourceId != null && disabledResources().contains(resourceId);
    }

    /^* The integral-cost rounding policy: read live, default {@code ceil}. ^/
    public static RoundingMode integralCostRounding() {
        return ConfigDiagnostics.readOrDefault(INTEGRAL_COST_ROUNDING_KEY,
                () -> INTEGRAL_COST_ROUNDING.get(), RoundingMode.CEIL);
    }

    /^* Whether core-tracked cooldowns persist: read live, default off. ^/
    public static boolean persistExternalCooldowns() {
        return ConfigDiagnostics.readOrDefault(PERSIST_EXTERNAL_COOLDOWNS_KEY,
                () -> PERSIST_EXTERNAL_COOLDOWNS.get(), false);
    }

    /^* The menu's undeclared-ability rule: read live, default visible. ^/
    public static UndeclaredVisibility undeclaredAbilities() {
        return ConfigDiagnostics.readOrDefault(UNDECLARED_ABILITIES_KEY,
                () -> UNDECLARED_ABILITIES.get(), UndeclaredVisibility.VISIBLE);
    }

    /^* The area-radius ceiling: read live, default 64 blocks. ^/
    public static double maxAreaRadius() {
        return ConfigDiagnostics.readOrDefault(MAX_AREA_RADIUS_KEY,
                () -> MAX_AREA_RADIUS.get(), 64.0);
    }

    /^* The per-player activation ceiling: read live, 0 = unlimited. ^/
    public static int activationRatePerSecond() {
        return ConfigDiagnostics.readOrDefault(ACTIVATION_RATE_KEY,
                () -> ACTIVATION_RATE.get(), 0);
    }

    /^* The malformed-payload log mode: read live, default once-per-key. ^/
    public static RefusalLogMode malformedPayloadLog() {
        return ConfigDiagnostics.readOrDefault(MALFORMED_PAYLOAD_LOG_KEY,
                () -> MALFORMED_PAYLOAD_LOG.get(), RefusalLogMode.ONCE_PER_KEY);
    }

    // --- mastery readers (REQ-CORE-12; all live, all default-safe) ---

    /^* Whether the mastery system runs at all: read live, default on. ^/
    public static boolean masteryEnabled() {
        return ConfigDiagnostics.readOrDefault(MASTERY_ENABLED_KEY,
                () -> MASTERY_ENABLED.get(), true);
    }

    /^* The global routed-gain multiplier: read live, default 1.0. ^/
    public static double masteryGlobalGainMultiplier() {
        return ConfigDiagnostics.readOrDefault(MASTERY_GAIN_MULTIPLIER_KEY,
                () -> MASTERY_GAIN_MULTIPLIER.get(), 1.0);
    }

    /^* The SOFT-cap XP factor: read live, default 0.5. ^/
    public static double masterySoftCapXpFactor() {
        return ConfigDiagnostics.readOrDefault(MASTERY_SOFT_CAP_XP_FACTOR_KEY,
                () -> MASTERY_SOFT_CAP_XP_FACTOR.get(), 0.5);
    }

    /^*
     * Whether an ability is blacklisted from the mastery system (the
     * owner's switch): read live, default empty - a listed id behaves
     * as if never declared at every award, effect and query read. The
     * answer is the union of the config entries and the domain defaults
     * {@link MasteryExclusions} carries (core's config default can never
     * name another mod's ids).
     *
     * @param id the ability id to test (null never matches)
     * @return true when the id is listed or domain-excluded
     ^/
    public static boolean masteryBlacklisted(ResourceLocation id) {
        if (id == null) {
            return false;
        }
        if (MasteryExclusions.excluded(id)) {
            return true;
        }
        List<? extends String> entries = ConfigDiagnostics.readOrDefault(
                MASTERY_BLACKLIST_KEY, () -> MASTERY_BLACKLIST.get(), List.of());
        String key = id.toString();
        for (String entry : entries) {
            if (entry.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /^*
     * The cap mode for one ability id: an exact {@code namespace=mode}
     * entry wins, else the {@code *} default, else SOFT (the shipped
     * default). Read live so a config reload applies to the next award
     * and the next query.
     ^/
    public static CapMode masteryCapMode(ResourceLocation id) {
        List<? extends String> entries = ConfigDiagnostics.readOrDefault(
                MASTERY_CAP_MODES_KEY, () -> MASTERY_CAP_MODES.get(), List.of("*=soft"));
        return capModeFrom(entries, id == null ? "" : id.getNamespace());
    }

    /^*
     * The pure mode lookup (fixtures pin this without a config): exact
     * namespace match, then the wildcard, then SOFT.
     *
     * @param entries validated {@code ns=mode} entries (may be empty)
     * @param namespace the ability id's namespace
     * @return the mode that applies
     ^/
    static CapMode capModeFrom(List<? extends String> entries, String namespace) {
        CapMode wildcard = CapMode.SOFT;
        for (String entry : entries) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue; // the validator's shape; never crash on a bad file
            }
            String scope = entry.substring(0, split);
            CapMode mode = "hard".equals(entry.substring(split + 1))
                    ? CapMode.HARD : CapMode.SOFT;
            if (namespace.equals(scope)) {
                return mode;
            }
            if ("*".equals(scope)) {
                wildcard = mode;
            }
        }
        return wildcard;
    }

    /^* The curve's first-step XP: read live, default 100. ^/
    public static double masteryLevelCurveBase() {
        return ConfigDiagnostics.readOrDefault(MASTERY_CURVE_BASE_KEY,
                () -> MASTERY_CURVE_BASE.get(), 100.0);
    }

    /^* The curve's growth factor: read live, default 1.15. ^/
    public static double masteryLevelCurveGrowth() {
        return ConfigDiagnostics.readOrDefault(MASTERY_CURVE_GROWTH_KEY,
                () -> MASTERY_CURVE_GROWTH.get(), 1.15);
    }

    /^* Default cost reduction per level: read live, default 0.005. ^/
    public static double masteryCostReductionPerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_COST_PER_LEVEL_KEY,
                () -> MASTERY_COST_PER_LEVEL.get(), 0.005);
    }

    /^* Default cost reduction cap: read live, default 0.25. ^/
    public static double masteryMaxCostReduction() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_COST_KEY,
                () -> MASTERY_MAX_COST.get(), 0.25);
    }

    /^* Default cast-time reduction per level: read live, default 0.005. ^/
    public static double masteryCastTimeReductionPerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_TIME_PER_LEVEL_KEY,
                () -> MASTERY_TIME_PER_LEVEL.get(), 0.005);
    }

    /^* Default cast-time reduction cap: read live, default 0.25. ^/
    public static double masteryMaxCastTimeReduction() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_TIME_KEY,
                () -> MASTERY_MAX_TIME.get(), 0.25);
    }

    /^* Default power increase per level: read live, default 0.01. ^/
    public static double masteryPowerIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_POWER_PER_LEVEL_KEY,
                () -> MASTERY_POWER_PER_LEVEL.get(), 0.01);
    }

    /^* Default power increase cap: read live, default 0.5. ^/
    public static double masteryMaxPowerIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_POWER_KEY,
                () -> MASTERY_MAX_POWER.get(), 0.5);
    }

    /^* Default duration increase per level: read live, default 0.01. ^/
    public static double masteryDurationIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_DURATION_PER_LEVEL_KEY,
                () -> MASTERY_DURATION_PER_LEVEL.get(), 0.01);
    }

    /^* Default duration increase cap: read live, default 0.5. ^/
    public static double masteryMaxDurationIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_DURATION_KEY,
                () -> MASTERY_MAX_DURATION.get(), 0.5);
    }

    /^* Default range increase per level: read live, default 0.05. ^/
    public static double masteryRangeIncreasePerLevel() {
        return ConfigDiagnostics.readOrDefault(MASTERY_RANGE_PER_LEVEL_KEY,
                () -> MASTERY_RANGE_PER_LEVEL.get(), 0.05);
    }

    /^* Default range increase cap: read live, default 0.25. ^/
    public static double masteryMaxRangeIncrease() {
        return ConfigDiagnostics.readOrDefault(MASTERY_MAX_RANGE_KEY,
                () -> MASTERY_MAX_RANGE.get(), 0.25);
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.abilitycore.api.MasteryExclusions;
import org.slf4j.Logger;

/^*
 * Core's reference configuration (REQ-CFG-01/02, issue #9) - the fabric
 * arm: the same keys, enums and readers as the spec arms, backed by
 * {@code config/ability_core.json} - read once at init, the keys
 * mirroring the TOML's dotted paths as nested JSON objects
 * ({@code gameplay.healthCostsCanKill} becomes
 * {@code {"gameplay": {"healthCostsCanKill": true}}}). Every key is
 * optional; an absent, unreadable or malformed file leaves the shipped
 * defaults standing, so every reader's answer matches the spec arms
 * until a pack edits the file.
 *
 * <p>There is no spec on this loader and {@link ConfigDiagnostics} stays
 * loader-side: the JSON accessors are null-safe by construction, so the
 * readOrDefault wrapper has no failing read to observe - a value of the
 * wrong JSON type still reports at WARN and falls back, the same
 * loud-but-safe contract. The client preference
 * ({@code diagnostics.playerNotices}) rides the same file here - one
 * file serves both sides.</p>
 *
 * <p>Values are read live through the override layer on every use - the
 * parsed object is the config's whole state, never cached per key - so
 * a restart with an edited file applies on the next read.</p>
 ^/
public final class CoreConfig {

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* The server key controlling eligibility refusal debug logging. ^/
    public static final String REFUSAL_LOG_KEY = "diagnostics.refusalLog";

    /^* The client reference key for player-visible diagnostics notices. ^/
    public static final String PLAYER_NOTICES_KEY = "diagnostics.playerNotices";

    /^* Server key: a health cost may reduce the caster to 0 (kill). ^/
    public static final String HEALTH_COSTS_CAN_KILL_KEY = "gameplay.healthCostsCanKill";

    /^* Server key: resource ids whose costs are refused everywhere. ^/
    public static final String DISABLED_RESOURCES_KEY = "gameplay.disabledResources";

    /^* Server key: how a fractional cost rounds against an integral pool. ^/
    public static final String INTEGRAL_COST_ROUNDING_KEY = "gameplay.integralCostRounding";

    /^* Server key: persist core-tracked cooldowns across rejoins/restarts. ^/
    public static final String PERSIST_EXTERNAL_COOLDOWNS_KEY =
            "gameplay.persistExternalCooldowns";

    /^* Server key: whether the menu lists abilities with no visibility rule. ^/
    public static final String UNDECLARED_ABILITIES_KEY = "menu.undeclaredAbilities";

    /^* Server key: the largest client-proposed area radius accepted. ^/
    public static final String MAX_AREA_RADIUS_KEY = "targeting.maxAreaRadius";

    /^* Server key: activations allowed per player per second (0 = none). ^/
    public static final String ACTIVATION_RATE_KEY = "network.activationRatePerSecond";

    /^* Server key: how malformed activation payloads reach the log. ^/
    public static final String MALFORMED_PAYLOAD_LOG_KEY = "diagnostics.malformedPayloadLog";

    // --- mastery / experience policy (REQ-CORE-12) ---

    /^* Server key: the mastery system master switch. ^/
    public static final String MASTERY_ENABLED_KEY = "mastery.enabled";

    /^* Server key: global multiplier on every routed XP grant. ^/
    public static final String MASTERY_GAIN_MULTIPLIER_KEY = "mastery.globalGainMultiplier";

    /^* Server key: XP for the first level step (curve fallback). ^/
    public static final String MASTERY_CURVE_BASE_KEY = "mastery.levelCurveBase";

    /^* Server key: per-step growth of the XP curve (1 = linear). ^/
    public static final String MASTERY_CURVE_GROWTH_KEY = "mastery.levelCurveGrowth";

    /^* Server key: the COST approach rate toward its asymptote. ^/
    public static final String MASTERY_COST_PER_LEVEL_KEY = "mastery.costReductionPerLevel";

    /^* Server key: the cost-reduction asymptote (X). ^/
    public static final String MASTERY_MAX_COST_KEY = "mastery.maxCostReduction";

    /^* Server key: the CAST_TIME approach rate toward its asymptote. ^/
    public static final String MASTERY_TIME_PER_LEVEL_KEY = "mastery.castTimeReductionPerLevel";

    /^* Server key: the cast-time-reduction asymptote (Z). ^/
    public static final String MASTERY_MAX_TIME_KEY = "mastery.maxCastTimeReduction";

    /^* Server key: the POWER approach rate toward its asymptote. ^/
    public static final String MASTERY_POWER_PER_LEVEL_KEY = "mastery.powerIncreasePerLevel";

    /^* Server key: the power-bonus asymptote (Y). ^/
    public static final String MASTERY_MAX_POWER_KEY = "mastery.maxPowerIncrease";

    /^* Server key: the DURATION approach rate toward its asymptote. ^/
    public static final String MASTERY_DURATION_PER_LEVEL_KEY = "mastery.durationIncreasePerLevel";

    /^* Server key: the duration-bonus asymptote (A). ^/
    public static final String MASTERY_MAX_DURATION_KEY = "mastery.maxDurationIncrease";

    /^* Server key: the RANGE approach rate toward its asymptote. ^/
    public static final String MASTERY_RANGE_PER_LEVEL_KEY = "mastery.rangeIncreasePerLevel";

    /^* Server key: the range-bonus asymptote (A). ^/
    public static final String MASTERY_MAX_RANGE_KEY = "mastery.maxRangeIncrease";

    /^* Server key: per-integration cap modes ({@code ns=soft|hard}, {@code *} default). ^/
    public static final String MASTERY_CAP_MODES_KEY = "mastery.capModes";

    /^* Server key: XP factor for gains at/above a cap under SOFT mode. ^/
    public static final String MASTERY_SOFT_CAP_XP_FACTOR_KEY = "mastery.softCapXpFactor";

    /^* Server key: ability ids excluded from the mastery system. ^/
    public static final String MASTERY_BLACKLIST_KEY = "mastery.blacklist";

    /^*
     * How an ability's cap behaves (the owner's switch, per integration):
     * HARD stops the level at the ability's {@code maxLevel}; SOFT keeps
     * levels growing past it with reduced XP.
     ^/
    public enum CapMode {
        /^* Levels grow past the cap; gains beyond it are reduced. ^/
        SOFT,
        /^* The level stops at the cap (the classic hard ceiling). ^/
        HARD
    }

    /^* Eligibility refusal debug-log modes (read live, see class javadoc). ^/
    public enum RefusalLogMode {
        /^* Log the first refusal per key, suppress repeats (default, spam-safe). ^/
        ONCE_PER_KEY,
        /^* Log every refusal - for debugging one stuck activation. ^/
        EVERY,
        /^* Log nothing. ^/
        OFF
    }

    /^* How a fractional cost rounds against an integral pool (hunger, XP). ^/
    public enum RoundingMode {
        /^* Round up - never under-charge what the check approved (default). ^/
        CEIL,
        /^* Round down - never over-charge a fractional cost. ^/
        FLOOR,
        /^* Round to the nearest whole unit. ^/
        NEAREST
    }

    /^* Whether the menu lists an ability that declared no visibility rule. ^/
    public enum UndeclaredVisibility {
        /^* List it - the never-guess default (hiding would punish adopters). ^/
        VISIBLE,
        /^* Hide it - a pack's choice for provider-bar-exclusive abilities. ^/
        HIDDEN
    }

    private CoreConfig() {
    }

    // --- the JSON override layer (config/ability_core.json) ---

    /^* The parsed overrides; null when no file exists or it is unreadable. ^/
    private static com.google.gson.JsonObject fabricOverrides;

    /^* Called from the fabric entrypoint at init. ^/
    public static void register() {
        try {
            var path = net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getConfigDir().resolve("ability_core.json");
            if (!java.nio.file.Files.exists(path)) {
                return;
            }
            try (var reader = java.nio.file.Files.newBufferedReader(path)) {
                fabricOverrides = com.google.gson.JsonParser.parseReader(reader)
                        .getAsJsonObject();
            }
            LOGGER.info("Loaded the fabric config overrides from {}", path);
        } catch (Exception configNoise) {
            LOGGER.warn("Could not read the fabric config overrides; the defaults stand: {}",
                    configNoise.toString());
        }
    }

    /^*
     * Walks one dotted key through the parsed overrides
     * ({@code mastery.blacklist} -> overrides.mastery.blacklist).
     ^/
    private static com.google.gson.JsonElement element(String dottedKey) {
        if (fabricOverrides == null) {
            return null;
        }
        com.google.gson.JsonElement value = fabricOverrides;
        for (String part : dottedKey.split("\\.")) {
            value = value != null && value.isJsonObject()
                    ? value.getAsJsonObject().get(part) : null;
        }
        return value;
    }

    private static String stringOverride(String key) {
        var value = element(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    private static Boolean booleanOverride(String key) {
        var value = element(key);
        return value != null && value.isJsonPrimitive()
                ? Boolean.valueOf(value.getAsBoolean()) : null;
    }

    private static Integer intOverride(String key) {
        var value = element(key);
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }
        try {
            return Integer.valueOf(value.getAsInt());
        } catch (RuntimeException badType) {
            report(key, badType);
            return null;
        }
    }

    private static Double doubleOverride(String key) {
        var value = element(key);
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }
        try {
            return Double.valueOf(value.getAsDouble());
        } catch (RuntimeException badType) {
            report(key, badType);
            return null;
        }
    }

    private static <E extends Enum<E>> E enumOverride(String key, Class<E> type) {
        String text = stringOverride(key);
        if (text == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException badName) {
            report(key, badName);
            return null;
        }
    }

    private static List<String> listOverride(String key) {
        var value = element(key);
        if (value == null || !value.isJsonArray()) {
            return null;
        }
        List<String> entries = new ArrayList<>();
        for (var item : value.getAsJsonArray()) {
            if (item.isJsonPrimitive()) {
                entries.add(item.getAsString());
            }
        }
        return entries;
    }

    private static void report(String key, RuntimeException cause) {
        LOGGER.warn("Config key {} held an invalid value ({}); using the default",
                key, cause.toString());
    }

    // --- readers (the spec arms' surface, live, default-safe) ---

    /^*
     * The refusal-log mode as core's readers see it: read live, so the
     * next refusal after a restart with an edited file uses the new
     * value, and never throws.
     ^/
    public static RefusalLogMode refusalLogMode() {
        RefusalLogMode override = enumOverride(REFUSAL_LOG_KEY, RefusalLogMode.class);
        return override != null ? override : RefusalLogMode.ONCE_PER_KEY;
    }

    /^* Whether a health cost may kill: read live, default yes. ^/
    public static boolean healthCostsCanKill() {
        Boolean override = booleanOverride(HEALTH_COSTS_CAN_KILL_KEY);
        return override != null ? override : true;
    }

    /^*
     * The resource ids a pack has banned: read live as the declared list
     * (never cached), empty when none - the caller treats a member
     * exactly like an absent provider (fail-closed refusal).
     ^/
    public static List<String> disabledResources() {
        List<String> override = listOverride(DISABLED_RESOURCES_KEY);
        return override != null ? List.copyOf(override) : List.of();
    }

    /^* Whether an id is banned by {@link #disabledResources()} (live). ^/
    public static boolean resourceDisabled(String resourceId) {
        return resourceId != null && disabledResources().contains(resourceId);
    }

    /^* The integral-cost rounding policy: read live, default {@code ceil}. ^/
    public static RoundingMode integralCostRounding() {
        RoundingMode override = enumOverride(INTEGRAL_COST_ROUNDING_KEY, RoundingMode.class);
        return override != null ? override : RoundingMode.CEIL;
    }

    /^* Whether core-tracked cooldowns persist: read live, default off. ^/
    public static boolean persistExternalCooldowns() {
        Boolean override = booleanOverride(PERSIST_EXTERNAL_COOLDOWNS_KEY);
        return override != null ? override : false;
    }

    /^* The menu's undeclared-ability rule: read live, default visible. ^/
    public static UndeclaredVisibility undeclaredAbilities() {
        UndeclaredVisibility override =
                enumOverride(UNDECLARED_ABILITIES_KEY, UndeclaredVisibility.class);
        return override != null ? override : UndeclaredVisibility.VISIBLE;
    }

    /^* The area-radius ceiling: read live, default 64 blocks. ^/
    public static double maxAreaRadius() {
        Double override = doubleOverride(MAX_AREA_RADIUS_KEY);
        return override != null ? override : 64.0;
    }

    /^* The per-player activation ceiling: read live, 0 = unlimited. ^/
    public static int activationRatePerSecond() {
        Integer override = intOverride(ACTIVATION_RATE_KEY);
        return override != null ? override : 0;
    }

    /^* The malformed-payload log mode: read live, default once-per-key. ^/
    public static RefusalLogMode malformedPayloadLog() {
        RefusalLogMode override = enumOverride(MALFORMED_PAYLOAD_LOG_KEY, RefusalLogMode.class);
        return override != null ? override : RefusalLogMode.ONCE_PER_KEY;
    }

    // --- mastery readers (REQ-CORE-12; all live, all default-safe) ---

    /^* Whether the mastery system runs at all: read live, default on. ^/
    public static boolean masteryEnabled() {
        Boolean override = booleanOverride(MASTERY_ENABLED_KEY);
        return override != null ? override : true;
    }

    /^* The global routed-gain multiplier: read live, default 1.0. ^/
    public static double masteryGlobalGainMultiplier() {
        Double override = doubleOverride(MASTERY_GAIN_MULTIPLIER_KEY);
        return override != null ? override : 1.0;
    }

    /^* The SOFT-cap XP factor: read live, default 0.5. ^/
    public static double masterySoftCapXpFactor() {
        Double override = doubleOverride(MASTERY_SOFT_CAP_XP_FACTOR_KEY);
        return override != null ? override : 0.5;
    }

    /^*
     * Whether an ability is blacklisted from the mastery system (the
     * owner's switch): read live, default empty - a listed id behaves
     * as if never declared at every award, effect and query read. The
     * answer is the union of the config entries and the domain defaults
     * {@link MasteryExclusions} carries (core's config default can never
     * name another mod's ids).
     *
     * @param id the ability id to test (null never matches)
     * @return true when the id is listed or domain-excluded
     ^/
    public static boolean masteryBlacklisted(ResourceLocation id) {
        if (id == null) {
            return false;
        }
        if (MasteryExclusions.excluded(id)) {
            return true;
        }
        List<String> entries = listOverride(MASTERY_BLACKLIST_KEY);
        if (entries == null) {
            return false;
        }
        String key = id.toString();
        for (String entry : entries) {
            if (entry.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /^*
     * The cap mode for one ability id: an exact {@code namespace=mode}
     * entry wins, else the {@code *} default, else SOFT (the shipped
     * default). Read live so a restart with an edited file applies to
     * the next award and the next query.
     ^/
    public static CapMode masteryCapMode(ResourceLocation id) {
        List<String> entries = listOverride(MASTERY_CAP_MODES_KEY);
        return capModeFrom(entries != null ? entries : List.of("*=soft"),
                id == null ? "" : id.getNamespace());
    }

    /^*
     * The pure mode lookup (fixtures pin this without a config): exact
     * namespace match, then the wildcard, then SOFT.
     *
     * @param entries validated {@code ns=mode} entries (may be empty)
     * @param namespace the ability id's namespace
     * @return the mode that applies
     ^/
    static CapMode capModeFrom(List<String> entries, String namespace) {
        CapMode wildcard = CapMode.SOFT;
        for (String entry : entries) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue; // the validator's shape; never crash on a bad file
            }
            String scope = entry.substring(0, split);
            CapMode mode = "hard".equals(entry.substring(split + 1))
                    ? CapMode.HARD : CapMode.SOFT;
            if (namespace.equals(scope)) {
                return mode;
            }
            if ("*".equals(scope)) {
                wildcard = mode;
            }
        }
        return wildcard;
    }

    /^* The curve's first-step XP: read live, default 100. ^/
    public static double masteryLevelCurveBase() {
        Double override = doubleOverride(MASTERY_CURVE_BASE_KEY);
        return override != null ? override : 100.0;
    }

    /^* The curve's growth factor: read live, default 1.15. ^/
    public static double masteryLevelCurveGrowth() {
        Double override = doubleOverride(MASTERY_CURVE_GROWTH_KEY);
        return override != null ? override : 1.15;
    }

    /^* Default cost reduction per level: read live, default 0.005. ^/
    public static double masteryCostReductionPerLevel() {
        Double override = doubleOverride(MASTERY_COST_PER_LEVEL_KEY);
        return override != null ? override : 0.005;
    }

    /^* Default cost reduction cap: read live, default 0.25. ^/
    public static double masteryMaxCostReduction() {
        Double override = doubleOverride(MASTERY_MAX_COST_KEY);
        return override != null ? override : 0.25;
    }

    /^* Default cast-time reduction per level: read live, default 0.005. ^/
    public static double masteryCastTimeReductionPerLevel() {
        Double override = doubleOverride(MASTERY_TIME_PER_LEVEL_KEY);
        return override != null ? override : 0.005;
    }

    /^* Default cast-time reduction cap: read live, default 0.25. ^/
    public static double masteryMaxCastTimeReduction() {
        Double override = doubleOverride(MASTERY_MAX_TIME_KEY);
        return override != null ? override : 0.25;
    }

    /^* Default power increase per level: read live, default 0.01. ^/
    public static double masteryPowerIncreasePerLevel() {
        Double override = doubleOverride(MASTERY_POWER_PER_LEVEL_KEY);
        return override != null ? override : 0.01;
    }

    /^* Default power increase cap: read live, default 0.5. ^/
    public static double masteryMaxPowerIncrease() {
        Double override = doubleOverride(MASTERY_MAX_POWER_KEY);
        return override != null ? override : 0.5;
    }

    /^* Default duration increase per level: read live, default 0.01. ^/
    public static double masteryDurationIncreasePerLevel() {
        Double override = doubleOverride(MASTERY_DURATION_PER_LEVEL_KEY);
        return override != null ? override : 0.01;
    }

    /^* Default duration increase cap: read live, default 0.5. ^/
    public static double masteryMaxDurationIncrease() {
        Double override = doubleOverride(MASTERY_MAX_DURATION_KEY);
        return override != null ? override : 0.5;
    }

    /^* Default range increase per level: read live, default 0.05. ^/
    public static double masteryRangeIncreasePerLevel() {
        Double override = doubleOverride(MASTERY_RANGE_PER_LEVEL_KEY);
        return override != null ? override : 0.05;
    }

    /^* Default range increase cap: read live, default 0.25. ^/
    public static double masteryMaxRangeIncrease() {
        Double override = doubleOverride(MASTERY_MAX_RANGE_KEY);
        return override != null ? override : 0.25;
    }
}

*/
//?}
