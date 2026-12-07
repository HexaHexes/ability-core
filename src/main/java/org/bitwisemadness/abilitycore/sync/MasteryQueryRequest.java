//? if neoforge {
package org.bitwisemadness.abilitycore.sync;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.bitwisemadness.abilitycore.AbilityCore;
import org.slf4j.Logger;

/**
 * The explicit mastery query (REQ-CORE-12): a client asks for one
 * player's mastery snapshot and the server answers with
 * {@link MasteryQueryResponse}. The pair is core's only clientbound
 * exchange and it is <b>solicited</b> - core never pushes game data
 * (docs/sync.md). Display-only: an offline or unknown player answers
 * with empty entries, never an error.
 *
 * <p>Additive payload types do not bump the channel version - only a
 * codec change to a registered payload does (docs/sync.md's checklist).
 * A client that predates this type simply never sends the request.</p>
 *
 * @param targetPlayer the queried player's UUID as a string
 */
public record MasteryQueryRequest(String targetPlayer) implements CustomPacketPayload {

    public static final Type<MasteryQueryRequest> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AbilityCore.MOD_ID, "mastery_query_request"));

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final StreamCodec<RegistryFriendlyByteBuf, MasteryQueryRequest> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, MasteryQueryRequest::targetPlayer,
                    MasteryQueryRequest::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Client-side send helper: request {@code target}'s snapshot. */
    public static void sendToServer(UUID target) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                new MasteryQueryRequest(target.toString()));
    }

    public static void handle(MasteryQueryRequest payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer serverPlayer)) {
                return;
            }
            ServerPlayer target;
            try {
                target = serverPlayer.server.getPlayerList()
                        .getPlayer(UUID.fromString(payload.targetPlayer()));
            } catch (IllegalArgumentException e) {
                LOGGER.error("Malformed mastery query target '{}'", payload.targetPlayer());
                return;
            }
            context.reply(MasteryQueryResponse.of(payload.targetPlayer(), target));
        });
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.sync;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/^*
 * The explicit mastery query (REQ-CORE-12): a client asks for one
 * player's mastery snapshot and the server answers with
 * {@link MasteryQueryResponse}. The pair is core's only clientbound
 * exchange and it is <b>solicited</b> - core never pushes game data
 * (docs/sync.md). Display-only: an offline or unknown player answers
 * with empty entries, never an error.
 *
 * <p>Additive message types do not bump the channel protocol - only a
 * codec change to a registered message does (docs/sync.md's checklist).
 * A client that predates this type simply never sends the request.</p>
 *
 * @param targetPlayer the queried player's UUID as a string
 ^/
public record MasteryQueryRequest(String targetPlayer) {

    private static final Logger LOGGER = LogUtils.getLogger();

    /^* Writes the wire form: the echoed uuid. ^/
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(targetPlayer);
    }

    /^* Reads what {@link #encode} wrote. ^/
    public static MasteryQueryRequest decode(FriendlyByteBuf buffer) {
        return new MasteryQueryRequest(buffer.readUtf());
    }

    /^* Client-side send helper: request {@code target}'s snapshot. ^/
    public static void sendToServer(UUID target) {
        NetworkRegistration.CHANNEL.sendToServer(new MasteryQueryRequest(target.toString()));
    }

    /^*
     * Server-side handler: builds the answer and sends it to the requester.
     * The channel's {@code consumerMainThread} runs this on the server
     * thread (the neoforge handler's own {@code context.enqueueWork} is the
     * channel's job here).
     ^/
    public static void handle(MasteryQueryRequest payload,
            Supplier<NetworkEvent.Context> context) {
        ServerPlayer requester = context.get().getSender();
        if (requester == null) {
            return; // serverbound receipt with no sender: nobody to answer
        }
        MasteryQueryResponse answer = build(payload, requester);
        if (answer != null) {
            NetworkRegistration.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> requester), answer);
        }
    }

    /^*
     * The relay's build half: resolve the target against the live player
     * list and answer it - an offline or unknown player answers with the
     * echo and empty entries, never an error. Public for the gametest:
     * forge's {@code NetworkEvent.Context} has no constructible test
     * double (its constructors are private), so the transport half - the
     * context's sender and the channel send - stays untested glue.
     *
     * @param payload    the request as it arrived
     * @param requester  the player asking (the serverbound sender)
     * @return the answer, or null when the target is not a parseable uuid
     *         (logged and dropped - the neoforge handler's early return)
     ^/
    @Nullable
    public static MasteryQueryResponse build(MasteryQueryRequest payload, ServerPlayer requester) {
        ServerPlayer target;
        try {
            target = requester.server.getPlayerList()
                    .getPlayer(UUID.fromString(payload.targetPlayer()));
        } catch (IllegalArgumentException e) {
            LOGGER.error("Malformed mastery query target '{}'", payload.targetPlayer());
            return null;
        }
        return MasteryQueryResponse.of(payload.targetPlayer(), target);
    }
}

*/
//?}
