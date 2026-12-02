package org.bitwisemadness.abilitycore.sync;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.bitwisemadness.abilitycore.AbilityCore;

/**
 * Network channel registration (REQ-CORE-08, ADR-003) - forge's
 * {@link SimpleChannel} shape of the neoforge versioned/optional registrar.
 *
 * <p>Forge has no RegisterPayloadHandlersEvent: the channel is created and
 * its messages registered from the mod constructor (see
 * {@link org.bitwisemadness.abilitycore.AbilityCore}), which is also when the
 * handshake starts advertising it. The protocol string keeps the registrar's
 * version history (docs/sync.md: {@code versioned("6")}), and
 * {@code acceptMissingOr} is {@code optional()}'s exact spelling - a peer
 * without the channel connects (absence tolerated), a peer on another version
 * refuses (skew never tolerated).</p>
 *
 * <p>Payload inventory (current), one message id per type on this channel:</p>
 * <ul>
 *   <li>0 {@link ActivateAbilityPayload} - serverbound (client intent, server
 *       resolves through the pipeline)</li>
 *   <li>1 {@link ReleaseAbilityPayload} - serverbound (client key-up, routes
 *       to the pipeline's release half)</li>
 *   <li>2 {@link MasteryQueryRequest} - serverbound (REQ-CORE-12)</li>
 *   <li>3 {@link MasteryQueryResponse} - clientbound (the solicited answer)</li>
 *   <li>4 {@link DefinitionOverlaySync} - clientbound (the data-map sync this
 *       line replaces with an explicit push: on login and after every
 *       datapack reload)</li>
 * </ul>
 *
 * <p>Consumers add their own payloads through {@link #CHANNEL} or their own
 * channels - the infrastructure (versioned handshake) is shared; the payload
 * inventory is per-consumer.</p>
 */
public final class NetworkRegistration {

    /** Wire protocol version; bump only for a breaking payload change. */
    private static final String PROTOCOL = "6";

    /**
     * The channel, created on first use - the mod constructor on both
     * physical sides, never later than the handshake that advertises it.
     */
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(AbilityCore.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .simpleChannel();

    private NetworkRegistration() {
    }

    /** Registers every message. Called from the mod constructor. */
    public static void register() {
        CHANNEL.messageBuilder(ActivateAbilityPayload.class, 0)
                .encoder(ActivateAbilityPayload::encode)
                .decoder(ActivateAbilityPayload::decode)
                // consumerMainThread enqueues onto the receiving side's main
                // thread and marks the packet handled - the neoforge handler's
                // own context.enqueueWork, done by the channel instead.
                .consumerMainThread(ActivateAbilityPayload::handle)
                .add();
        CHANNEL.messageBuilder(ReleaseAbilityPayload.class, 1)
                .encoder(ReleaseAbilityPayload::encode)
                .decoder(ReleaseAbilityPayload::decode)
                .consumerMainThread(ReleaseAbilityPayload::handle)
                .add();
        CHANNEL.messageBuilder(MasteryQueryRequest.class, 2)
                .encoder(MasteryQueryRequest::encode)
                .decoder(MasteryQueryRequest::decode)
                .consumerMainThread(MasteryQueryRequest::handle)
                .add();
        CHANNEL.messageBuilder(MasteryQueryResponse.class, 3)
                .encoder(MasteryQueryResponse::encode)
                .decoder(MasteryQueryResponse::decode)
                .consumerMainThread(MasteryQueryResponse::handle)
                .add();
        CHANNEL.messageBuilder(DefinitionOverlaySync.class, 4)
                .encoder(DefinitionOverlaySync::encode)
                .decoder(DefinitionOverlaySync::decode)
                .consumerMainThread(DefinitionOverlaySync::handle)
                .add();
    }
}
