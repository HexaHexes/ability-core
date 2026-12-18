//? if neoforge {
package org.bitwisemadness.abilitycore.sync;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.bitwisemadness.abilitycore.api.MasteryAxis;
import org.bitwisemadness.abilitycore.api.MasteryEffects;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.bitwisemadness.abilitycore.api.MasteryTarget;
import org.bitwisemadness.abilitycore.config.CoreConfig;
import org.bitwisemadness.abilitycore.mastery.MasteryAttachments;
import org.bitwisemadness.abilitycore.mastery.MasteryLevels;
import org.bitwisemadness.abilitycore.mastery.MasteryOverlays;
import org.jetbrains.annotations.Nullable;

/**
 * The mastery snapshot a query answers with (REQ-CORE-12): one entry per
 * stored target (kind, id, XP, derived level, in-level progress, and the
 * ability's current effect bonuses), sorted for a stable UI, echoing the
 * requested player so a client can correlate replies. An offline player
 * answers with the echo and empty entries.
 *
 * <p>The client fires {@link MasteryQueryAnsweredEvent} when this
 * arrives; core keeps no client-side copy (display-only, solicited-only
 * - docs/sync.md).</p>
 *
 * @param targetPlayer the queried player's UUID as echoed
 * @param entries      the stored targets (unmodifiable)
 */
public record MasteryQueryResponse(String targetPlayer, List<Entry> entries)
        implements CustomPacketPayload {

    /**
     * One stored target's snapshot.
     *
     * @param kind     {@code ABILITY} / {@code CATEGORY} / {@code SUBCATEGORY}
     * @param id       the target id as a string
     * @param xp       raw stored XP
     * @param level    the level the XP reaches on the current curve
     * @param progress the pool's 0..1 fill inside that level (the row
     *                 meter's bar - server-computed like {@code level},
     *                 never recomputed client-side)
     * @param bonuses  the ability's CURRENT effect bonuses - one per
     *                 declared axis, server-evaluated against the
     *                 overlay-merged spec and this player's view (empty
     *                 for non-ability targets and undeclared axes: the
     *                 pane shows exactly what the server would apply)
     */
    public record Entry(String kind, String id, double xp, int level, double progress,
            List<Bonus> bonuses) {
    }

    /**
     * One declared effect axis's current multiplier.
     *
     * @param axis          {@code COST} / {@code CAST_TIME} / {@code POWER} /
     *                      {@code DURATION} / {@code RANGE}
     * @param multiplier    the value the domain would apply right now
     * @param masteryBonus  the slice owed to share-linked mastery abilities
     *                      (channel v6): the full multiplier minus the same
     *                      read at the ability's own level alone, so the
     *                      pane can show what a school (or any share
     *                      target) contributes - 0 when nothing shares in,
     *                      a HARD cap pins both reads equal, or a named
     *                      handler answers both reads alike
     */
    public record Bonus(String axis, double multiplier, double masteryBonus) {
    }

    public static final Type<MasteryQueryResponse> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AbilityCore.MOD_ID, "mastery_query_response"));

    /** Wire bound: entries are distinct targets, never near this many. */
    private static final int MAX_ENTRIES = 4096;

    /** Wire bound: one bonus per declared axis (four exist today). */
    private static final int MAX_BONUSES = 16;

    public static final StreamCodec<RegistryFriendlyByteBuf, MasteryQueryResponse> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public void encode(RegistryFriendlyByteBuf buf, MasteryQueryResponse value) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, value.targetPlayer());
                    buf.writeVarInt(value.entries().size());
                    for (Entry entry : value.entries()) {
                        ByteBufCodecs.STRING_UTF8.encode(buf, entry.kind());
                        ByteBufCodecs.STRING_UTF8.encode(buf, entry.id());
                        ByteBufCodecs.DOUBLE.encode(buf, entry.xp());
                        buf.writeVarInt(entry.level());
                        ByteBufCodecs.DOUBLE.encode(buf, entry.progress());
                        buf.writeVarInt(entry.bonuses().size());
                        for (Bonus bonus : entry.bonuses()) {
                            ByteBufCodecs.STRING_UTF8.encode(buf, bonus.axis());
                            ByteBufCodecs.DOUBLE.encode(buf, bonus.multiplier());
                            ByteBufCodecs.DOUBLE.encode(buf, bonus.masteryBonus());
                        }
                    }
                }

                @Override
                public MasteryQueryResponse decode(RegistryFriendlyByteBuf buf) {
                    String targetPlayer = ByteBufCodecs.STRING_UTF8.decode(buf);
                    int count = buf.readVarInt();
                    if (count < 0 || count > MAX_ENTRIES) {
                        throw new IllegalArgumentException(
                                "mastery query response entry count out of range: " + count);
                    }
                    List<Entry> entries = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        String kind = ByteBufCodecs.STRING_UTF8.decode(buf);
                        String id = ByteBufCodecs.STRING_UTF8.decode(buf);
                        double xp = ByteBufCodecs.DOUBLE.decode(buf);
                        int level = buf.readVarInt();
                        double progress = ByteBufCodecs.DOUBLE.decode(buf);
                        int bonusCount = buf.readVarInt();
                        if (bonusCount < 0 || bonusCount > MAX_BONUSES) {
                            throw new IllegalArgumentException(
                                    "mastery query response bonus count out of range: "
                                            + bonusCount);
                        }
                        List<Bonus> bonuses = new ArrayList<>(bonusCount);
                        for (int j = 0; j < bonusCount; j++) {
                            String axis = ByteBufCodecs.STRING_UTF8.decode(buf);
                            double multiplier = ByteBufCodecs.DOUBLE.decode(buf);
                            double masteryBonus = ByteBufCodecs.DOUBLE.decode(buf);
                            bonuses.add(new Bonus(axis, multiplier, masteryBonus));
                        }
                        entries.add(new Entry(kind, id, xp, level, progress,
                                List.copyOf(bonuses)));
                    }
                    return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Builds the answer for one requested player.
     *
     * @param targetPlayer the echoed request uuid (always present)
     * @param target       the online player, or null for empty entries
     * @return the snapshot
     */
    public static MasteryQueryResponse of(String targetPlayer, @Nullable ServerPlayer target) {
        if (target == null) {
            return new MasteryQueryResponse(targetPlayer, List.of());
        }
        var data = MasteryAttachments.data(target);
        List<Entry> entries = new ArrayList<>();
        data.entries().forEach((key, xp) -> {
            MasteryTarget parsed = MasteryTarget.parseKey(key);
            if (parsed != null) {
                boolean ability = parsed.kind() == MasteryTarget.Kind.ABILITY;
                if (ability && (CoreConfig.masteryBlacklisted(parsed.id())
                        || !MasteryOverlays.hasValidAxis(parsed.id()))) {
                    return; // excluded ids never reach a pane (blacklist / no axis)
                }
                int level = MasteryLevels.level(xp);
                double progress = MasteryLevels.progress(xp);
                if (ability) {
                    // HARD cap: the display's level stops and the bar pins
                    // full at the ability's cap (SOFT keeps both raw - its
                    // cap is the reduced XP, not the number)
                    MasterySpec spec = MasteryOverlays.specFor(parsed.id());
                    if (spec != null && spec.maxLevel() > 0
                            && level >= spec.maxLevel()
                            && CoreConfig.masteryCapMode(parsed.id())
                                    == CoreConfig.CapMode.HARD) {
                        level = spec.maxLevel();
                        progress = 1.0;
                    }
                }
                entries.add(new Entry(parsed.kind().name(), parsed.id().toString(), xp,
                        level, progress,
                        ability ? bonusesFor(target, parsed.id()) : List.of()));
            }
        });
        entries.sort(Comparator.comparing(Entry::kind).thenComparing(Entry::id));
        return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
    }

    /**
     * One ability's CURRENT effect bonuses: every axis its spec declares,
     * evaluated against this player's live view - the overlay-merged spec
     * and the real handler/curve answer, so the pane shows exactly what
     * the server would apply (never a client-side re-derivation).
     */
    private static List<Bonus> bonusesFor(ServerPlayer player, ResourceLocation id) {
        MasterySpec spec = MasteryOverlays.specFor(id);
        if (spec == null || spec.effects().isEmpty()) {
            return List.of();
        }
        List<Bonus> bonuses = new ArrayList<>(spec.effects().size());
        for (MasteryAxis axis : MasteryAxis.values()) {
            if (spec.effects().containsKey(axis)) {
                bonuses.add(new Bonus(axis.name(),
                        MasteryEffects.multiplier(player, id, axis),
                        MasteryEffects.masteryContributionMultiplier(player, id, axis)));
            }
        }
        return List.copyOf(bonuses);
    }

    /** Client-side: hand the arrived snapshot to listeners (display code). */
    public static void handle(MasteryQueryResponse payload, IPayloadContext context) {
        context.enqueueWork(() -> NeoForge.EVENT_BUS.post(new MasteryQueryAnsweredEvent(payload)));
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.sync;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.NetworkEvent;
import org.bitwisemadness.abilitycore.api.MasteryAxis;
import org.bitwisemadness.abilitycore.api.MasteryEffects;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.bitwisemadness.abilitycore.api.MasteryTarget;
import org.bitwisemadness.abilitycore.config.CoreConfig;
import org.bitwisemadness.abilitycore.mastery.MasteryAttachments;
import org.bitwisemadness.abilitycore.mastery.MasteryLevels;
import org.bitwisemadness.abilitycore.mastery.MasteryOverlays;
import org.jetbrains.annotations.Nullable;

/^*
 * The mastery snapshot a query answers with (REQ-CORE-12): one entry per
 * stored target (kind, id, XP, derived level, in-level progress, and the
 * ability's current effect bonuses), sorted for a stable UI, echoing the
 * requested player so a client can correlate replies. An offline player
 * answers with the echo and empty entries.
 *
 * <p>The client fires {@link MasteryQueryAnsweredEvent} when this
 * arrives; core keeps no client-side copy (display-only, solicited-only
 * - docs/sync.md).</p>
 *
 * @param targetPlayer the queried player's UUID as echoed
 * @param entries      the stored targets (unmodifiable)
 ^/
public record MasteryQueryResponse(String targetPlayer, List<Entry> entries) {

    /^*
     * One stored target's snapshot.
     *
     * @param kind     {@code ABILITY} / {@code CATEGORY} / {@code SUBCATEGORY}
     * @param id       the target id as a string
     * @param xp       raw stored XP
     * @param level    the level the XP reaches on the current curve
     * @param progress the pool's 0..1 fill inside that level (the row
     *                 meter's bar - server-computed like {@code level},
     *                 never recomputed client-side)
     * @param bonuses  the ability's CURRENT effect bonuses - one per
     *                 declared axis, server-evaluated against the
     *                 overlay-merged spec and this player's view (empty
     *                 for non-ability targets and undeclared axes: the
     *                 pane shows exactly what the server would apply)
     ^/
    public record Entry(String kind, String id, double xp, int level, double progress,
            List<Bonus> bonuses) {
    }

    /^*
     * One declared effect axis's current multiplier.
     *
     * @param axis          {@code COST} / {@code CAST_TIME} / {@code POWER} /
     *                      {@code DURATION} / {@code RANGE}
     * @param multiplier    the value the domain would apply right now
     * @param masteryBonus  the slice owed to share-linked mastery abilities
     *                      (channel v6): the full multiplier minus the same
     *                      read at the ability's own level alone, so the
     *                      pane can show what a school (or any share
     *                      target) contributes - 0 when nothing shares in,
     *                      a HARD cap pins both reads equal, or a named
     *                      handler answers both reads alike
     ^/
    public record Bonus(String axis, double multiplier, double masteryBonus) {
    }

    /^* Wire bound: entries are distinct targets, never near this many. ^/
    private static final int MAX_ENTRIES = 4096;

    /^* Wire bound: one bonus per declared axis (four exist today). ^/
    private static final int MAX_BONUSES = 16;

    /^* Writes the wire form: nested lists with their bounds on read. ^/
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(targetPlayer);
        buffer.writeVarInt(entries.size());
        for (Entry entry : entries) {
            buffer.writeUtf(entry.kind());
            buffer.writeUtf(entry.id());
            buffer.writeDouble(entry.xp());
            buffer.writeVarInt(entry.level());
            buffer.writeDouble(entry.progress());
            buffer.writeVarInt(entry.bonuses().size());
            for (Bonus bonus : entry.bonuses()) {
                buffer.writeUtf(bonus.axis());
                buffer.writeDouble(bonus.multiplier());
                buffer.writeDouble(bonus.masteryBonus());
            }
        }
    }

    /^* Reads what {@link #encode} wrote; every count is bounded. ^/
    public static MasteryQueryResponse decode(FriendlyByteBuf buffer) {
        String targetPlayer = buffer.readUtf();
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            throw new IllegalArgumentException(
                    "mastery query response entry count out of range: " + count);
        }
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String kind = buffer.readUtf();
            String id = buffer.readUtf();
            double xp = buffer.readDouble();
            int level = buffer.readVarInt();
            double progress = buffer.readDouble();
            int bonusCount = buffer.readVarInt();
            if (bonusCount < 0 || bonusCount > MAX_BONUSES) {
                throw new IllegalArgumentException(
                        "mastery query response bonus count out of range: " + bonusCount);
            }
            List<Bonus> bonuses = new ArrayList<>(bonusCount);
            for (int j = 0; j < bonusCount; j++) {
                String axis = buffer.readUtf();
                double multiplier = buffer.readDouble();
                double masteryBonus = buffer.readDouble();
                bonuses.add(new Bonus(axis, multiplier, masteryBonus));
            }
            entries.add(new Entry(kind, id, xp, level, progress,
                    List.copyOf(bonuses)));
        }
        return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
    }

    /^*
     * Builds the answer for one requested player.
     *
     * @param targetPlayer the echoed request uuid (always present)
     * @param target       the online player, or null for empty entries
     * @return the snapshot
     ^/
    public static MasteryQueryResponse of(String targetPlayer, @Nullable ServerPlayer target) {
        if (target == null) {
            return new MasteryQueryResponse(targetPlayer, List.of());
        }
        var data = MasteryAttachments.data(target);
        List<Entry> entries = new ArrayList<>();
        data.entries().forEach((key, xp) -> {
            MasteryTarget parsed = MasteryTarget.parseKey(key);
            if (parsed != null) {
                boolean ability = parsed.kind() == MasteryTarget.Kind.ABILITY;
                if (ability && (CoreConfig.masteryBlacklisted(parsed.id())
                        || !MasteryOverlays.hasValidAxis(parsed.id()))) {
                    return; // excluded ids never reach a pane (blacklist / no axis)
                }
                int level = MasteryLevels.level(xp);
                double progress = MasteryLevels.progress(xp);
                if (ability) {
                    // HARD cap: the display's level stops and the bar pins
                    // full at the ability's cap (SOFT keeps both raw - its
                    // cap is the reduced XP, not the number)
                    MasterySpec spec = MasteryOverlays.specFor(parsed.id());
                    if (spec != null && spec.maxLevel() > 0
                            && level >= spec.maxLevel()
                            && CoreConfig.masteryCapMode(parsed.id())
                                    == CoreConfig.CapMode.HARD) {
                        level = spec.maxLevel();
                        progress = 1.0;
                    }
                }
                entries.add(new Entry(parsed.kind().name(), parsed.id().toString(), xp,
                        level, progress,
                        ability ? bonusesFor(target, parsed.id()) : List.of()));
            }
        });
        entries.sort(Comparator.comparing(Entry::kind).thenComparing(Entry::id));
        return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
    }

    /^*
     * One ability's CURRENT effect bonuses: every axis its spec declares,
     * evaluated against this player's live view - the overlay-merged spec
     * and the real handler/curve answer, so the pane shows exactly what
     * the server would apply (never a client-side re-derivation).
     ^/
    private static List<Bonus> bonusesFor(ServerPlayer player, ResourceLocation id) {
        MasterySpec spec = MasteryOverlays.specFor(id);
        if (spec == null || spec.effects().isEmpty()) {
            return List.of();
        }
        List<Bonus> bonuses = new ArrayList<>(spec.effects().size());
        for (MasteryAxis axis : MasteryAxis.values()) {
            if (spec.effects().containsKey(axis)) {
                bonuses.add(new Bonus(axis.name(),
                        MasteryEffects.multiplier(player, id, axis),
                        MasteryEffects.masteryContributionMultiplier(player, id, axis)));
            }
        }
        return List.copyOf(bonuses);
    }

    /^* Client-side: hand the arrived snapshot to listeners (display code). ^/
    public static void handle(MasteryQueryResponse payload,
            Supplier<NetworkEvent.Context> context) {
        // consumerMainThread already runs this on the client thread.
        MinecraftForge.EVENT_BUS.post(new MasteryQueryAnsweredEvent(payload));
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.sync;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.abilitycore.AbilityCoreConstants;
import org.bitwisemadness.abilitycore.api.MasteryAxis;
import org.bitwisemadness.abilitycore.api.MasteryEffects;
import org.bitwisemadness.abilitycore.api.MasterySpec;
import org.bitwisemadness.abilitycore.api.MasteryTarget;
import org.bitwisemadness.abilitycore.config.CoreConfig;
import org.bitwisemadness.abilitycore.mastery.MasteryAttachments;
import org.bitwisemadness.abilitycore.mastery.MasteryLevels;
import org.bitwisemadness.abilitycore.mastery.MasteryOverlays;
import org.jetbrains.annotations.Nullable;

/^*
 * The mastery snapshot a query answers with (REQ-CORE-12): one entry per
 * stored target (kind, id, XP, derived level, in-level progress, and the
 * ability's current effect bonuses), sorted for a stable UI, echoing the
 * requested player so a client can correlate replies - the fabric arm.
 * The identical wire order and build path as the neoforge arm; the
 * client receiver hands here from the client entrypoint, and the hop to
 * the answered event runs through the client's executor (the receiver is
 * already on the render thread; the executor hop mirrors the spec arms'
 * enqueueWork shape). An offline player answers with the echo and empty
 * entries.
 *
 * <p>The client fires {@link MasteryQueryAnsweredEvent} when this
 * arrives; core keeps no client-side copy (display-only, solicited-only
 * - docs/sync.md).</p>
 *
 * @param targetPlayer the queried player's UUID as echoed
 * @param entries      the stored targets (unmodifiable)
 ^/
public record MasteryQueryResponse(String targetPlayer, List<Entry> entries)
        implements CustomPacketPayload {

    /^*
     * One stored target's snapshot.
     *
     * @param kind     {@code ABILITY} / {@code CATEGORY} / {@code SUBCATEGORY}
     * @param id       the target id as a string
     * @param xp       raw stored XP
     * @param level    the level the XP reaches on the current curve
     * @param progress the pool's 0..1 fill inside that level (the row
     *                 meter's bar - server-computed like {@code level},
     *                 never recomputed client-side)
     * @param bonuses  the ability's CURRENT effect bonuses - one per
     *                 declared axis, server-evaluated against the
     *                 overlay-merged spec and this player's view (empty
     *                 for non-ability targets and undeclared axes: the
     *                 pane shows exactly what the server would apply)
     ^/
    public record Entry(String kind, String id, double xp, int level, double progress,
            List<Bonus> bonuses) {
    }

    /^*
     * One declared effect axis's current multiplier.
     *
     * @param axis          {@code COST} / {@code CAST_TIME} / {@code POWER} /
     *                      {@code DURATION} / {@code RANGE}
     * @param multiplier    the value the domain would apply right now
     * @param masteryBonus  the slice owed to share-linked mastery abilities
     *                      (channel v6): the full multiplier minus the same
     *                      read at the ability's own level alone, so the
     *                      pane can show what a school (or any share
     *                      target) contributes - 0 when nothing shares in,
     *                      a HARD cap pins both reads equal, or a named
     *                      handler answers both reads alike
     ^/
    public record Bonus(String axis, double multiplier, double masteryBonus) {
    }

    public static final Type<MasteryQueryResponse> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(
                    AbilityCoreConstants.MOD_ID, "mastery_query_response"));

    /^* Wire bound: entries are distinct targets, never near this many. ^/
    private static final int MAX_ENTRIES = 4096;

    /^* Wire bound: one bonus per declared axis (four exist today). ^/
    private static final int MAX_BONUSES = 16;

    public static final StreamCodec<RegistryFriendlyByteBuf, MasteryQueryResponse> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public void encode(RegistryFriendlyByteBuf buf, MasteryQueryResponse value) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, value.targetPlayer());
                    buf.writeVarInt(value.entries().size());
                    for (Entry entry : value.entries()) {
                        ByteBufCodecs.STRING_UTF8.encode(buf, entry.kind());
                        ByteBufCodecs.STRING_UTF8.encode(buf, entry.id());
                        ByteBufCodecs.DOUBLE.encode(buf, entry.xp());
                        buf.writeVarInt(entry.level());
                        ByteBufCodecs.DOUBLE.encode(buf, entry.progress());
                        buf.writeVarInt(entry.bonuses().size());
                        for (Bonus bonus : entry.bonuses()) {
                            ByteBufCodecs.STRING_UTF8.encode(buf, bonus.axis());
                            ByteBufCodecs.DOUBLE.encode(buf, bonus.multiplier());
                            ByteBufCodecs.DOUBLE.encode(buf, bonus.masteryBonus());
                        }
                    }
                }

                @Override
                public MasteryQueryResponse decode(RegistryFriendlyByteBuf buf) {
                    String targetPlayer = ByteBufCodecs.STRING_UTF8.decode(buf);
                    int count = buf.readVarInt();
                    if (count < 0 || count > MAX_ENTRIES) {
                        throw new IllegalArgumentException(
                                "mastery query response entry count out of range: " + count);
                    }
                    List<Entry> entries = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        String kind = ByteBufCodecs.STRING_UTF8.decode(buf);
                        String id = ByteBufCodecs.STRING_UTF8.decode(buf);
                        double xp = ByteBufCodecs.DOUBLE.decode(buf);
                        int level = buf.readVarInt();
                        double progress = ByteBufCodecs.DOUBLE.decode(buf);
                        int bonusCount = buf.readVarInt();
                        if (bonusCount < 0 || bonusCount > MAX_BONUSES) {
                            throw new IllegalArgumentException(
                                    "mastery query response bonus count out of range: "
                                            + bonusCount);
                        }
                        List<Bonus> bonuses = new ArrayList<>(bonusCount);
                        for (int j = 0; j < bonusCount; j++) {
                            String axis = ByteBufCodecs.STRING_UTF8.decode(buf);
                            double multiplier = ByteBufCodecs.DOUBLE.decode(buf);
                            double masteryBonus = ByteBufCodecs.DOUBLE.decode(buf);
                            bonuses.add(new Bonus(axis, multiplier, masteryBonus));
                        }
                        entries.add(new Entry(kind, id, xp, level, progress,
                                List.copyOf(bonuses)));
                    }
                    return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /^*
     * Builds the answer for one requested player.
     *
     * @param targetPlayer the echoed request uuid (always present)
     * @param target       the online player, or null for empty entries
     * @return the snapshot
     ^/
    public static MasteryQueryResponse of(String targetPlayer, @Nullable ServerPlayer target) {
        if (target == null) {
            return new MasteryQueryResponse(targetPlayer, List.of());
        }
        var data = MasteryAttachments.data(target);
        List<Entry> entries = new ArrayList<>();
        data.entries().forEach((key, xp) -> {
            MasteryTarget parsed = MasteryTarget.parseKey(key);
            if (parsed != null) {
                boolean ability = parsed.kind() == MasteryTarget.Kind.ABILITY;
                if (ability && (CoreConfig.masteryBlacklisted(parsed.id())
                        || !MasteryOverlays.hasValidAxis(parsed.id()))) {
                    return; // excluded ids never reach a pane (blacklist / no axis)
                }
                int level = MasteryLevels.level(xp);
                double progress = MasteryLevels.progress(xp);
                if (ability) {
                    // HARD cap: the display's level stops and the bar pins
                    // full at the ability's cap (SOFT keeps both raw - its
                    // cap is the reduced XP, not the number)
                    MasterySpec spec = MasteryOverlays.specFor(parsed.id());
                    if (spec != null && spec.maxLevel() > 0
                            && level >= spec.maxLevel()
                            && CoreConfig.masteryCapMode(parsed.id())
                                    == CoreConfig.CapMode.HARD) {
                        level = spec.maxLevel();
                        progress = 1.0;
                    }
                }
                entries.add(new Entry(parsed.kind().name(), parsed.id().toString(), xp,
                        level, progress,
                        ability ? bonusesFor(target, parsed.id()) : List.of()));
            }
        });
        entries.sort(Comparator.comparing(Entry::kind).thenComparing(Entry::id));
        return new MasteryQueryResponse(targetPlayer, List.copyOf(entries));
    }

    /^*
     * One ability's CURRENT effect bonuses: every axis its spec declares,
     * evaluated against this player's live view - the overlay-merged spec
     * and the real handler/curve answer, so the pane shows exactly what
     * the server would apply (never a client-side re-derivation).
     ^/
    private static List<Bonus> bonusesFor(ServerPlayer player, ResourceLocation id) {
        MasterySpec spec = MasteryOverlays.specFor(id);
        if (spec == null || spec.effects().isEmpty()) {
            return List.of();
        }
        List<Bonus> bonuses = new ArrayList<>(spec.effects().size());
        for (MasteryAxis axis : MasteryAxis.values()) {
            if (spec.effects().containsKey(axis)) {
                bonuses.add(new Bonus(axis.name(),
                        MasteryEffects.multiplier(player, id, axis),
                        MasteryEffects.masteryContributionMultiplier(player, id, axis)));
            }
        }
        return List.copyOf(bonuses);
    }

    /^*
     * Client-side: build the answered event and dispatch it on the main
     * thread - the spec arms' bus post, spelled through the fabric
     * invoker.
     ^/
    public static void handle(MasteryQueryResponse payload, ClientPlayNetworking.Context context) {
        context.client().execute(() -> MasteryQueryAnsweredEvent.EVENT.invoker()
                .onAnswered(new MasteryQueryAnsweredEvent(payload)));
    }
}

*/
//?}
