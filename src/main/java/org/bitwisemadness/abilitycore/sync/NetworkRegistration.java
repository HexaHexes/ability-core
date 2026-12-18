//? if neoforge {
package org.bitwisemadness.abilitycore.sync;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.bitwisemadness.abilitycore.AbilityCore;

/**
 * Network channel registration (REQ-CORE-08, ADR-003).
 *
 * <p>One registrar, {@code versioned("5").optional()} - the org-idiomatic
 * pattern verified against ISS and Better Spellcasting. {@code optional()}
 * tolerates channel <em>absence</em> (mod not installed on one side) but
 * never <em>version skew</em> - codec changes require a version bump shipped
 * to both sides together.</p>
 *
 * <p>Payload inventory (current):</p>
 * <ul>
 *   <li>{@link ActivateAbilityPayload} - playToServer (client intent, server
 *       resolves through the pipeline)</li>
 *   <li>{@link ReleaseAbilityPayload} - playToServer (client key-up, routes
 *       to the pipeline's release half)</li>
 * </ul>
 *
 * <p>Consumers add their own payloads (bar snapshots, deltas, assignment
 * requests) on the same channel version or their own channels - the
 * infrastructure (versioned/optional registrar) is shared; the payload
 * inventory is per-consumer.</p>
 */
@EventBusSubscriber(modid = AbilityCore.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NetworkRegistration {

    private NetworkRegistration() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(AbilityCore.MOD_ID)
                // Version history (docs/sync.md): 2 target hint (core#69),
                // 3 mode context (#113), 4 progress, 5 effect bonuses,
                // 6 mastery slice per bonus; additive types do not bump N.
                .versioned("6")
                .optional();

        registrar.playToServer(
                ActivateAbilityPayload.TYPE,
                ActivateAbilityPayload.STREAM_CODEC,
                ActivateAbilityPayload::handle
        );
        // The key-up half of activation (native-parity release channel):
        // additive type on the same versioned channel - no N bump
        registrar.playToServer(
                ReleaseAbilityPayload.TYPE,
                ReleaseAbilityPayload.STREAM_CODEC,
                ReleaseAbilityPayload::handle
        );
        // REQ-CORE-12: the explicit mastery query - one serverbound request,
        // one solicited clientbound answer, never a state push (docs/sync.md)
        registrar.playToServer(
                MasteryQueryRequest.TYPE,
                MasteryQueryRequest.STREAM_CODEC,
                MasteryQueryRequest::handle
        );
        registrar.playToClient(
                MasteryQueryResponse.TYPE,
                MasteryQueryResponse.STREAM_CODEC,
                MasteryQueryResponse::handle
        );
    }
}

//?} elif forge {
/*
package org.bitwisemadness.abilitycore.sync;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.bitwisemadness.abilitycore.AbilityCore;

/^*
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
 ^/
public final class NetworkRegistration {

    /^* Wire protocol version; bump only for a breaking payload change. ^/
    private static final String PROTOCOL = "6";

    /^*
     * The channel, created on first use - the mod constructor on both
     * physical sides, never later than the handshake that advertises it.
     ^/
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(AbilityCore.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .simpleChannel();

    private NetworkRegistration() {
    }

    /^* Registers every message. Called from the mod constructor. ^/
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

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.sync;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/^*
 * The fabric registrar: the same payload inventory as the spec arms'
 * registrar (3 serverbound + 2 clientbound), in the shape fabric gives a
 * mod - no channel concept, each payload type carrying its own id, so the
 * spec registrar's {@code versioned("6").optional()} contract maps to
 * both sides registering the same codecs and a peer without the mod
 * simply never sending on them (ADR-003's rule, spelled per payload on
 * fabric).
 *
 * <p>Called from the fabric entrypoint, which runs on both physical
 * sides: the codecs register before any receiver (fabric enforces the
 * order), the S2C codecs before the client entrypoint's receivers, and
 * the C2S receivers bind a JVM-global registry only the logical server
 * consults - on a dedicated server they serve the game, and in
 * singleplayer the integrated server shares this JVM and the same
 * registry. Every receiver hands straight to the payload's static
 * handler: fabric already runs play receivers on the server thread (the
 * spec arms' enqueueWork hop is that loader's equivalent).</p>
 ^/
public final class NetworkRegistration {

    private NetworkRegistration() {
    }

    /^* Registers every codec, then every C2S receiver. Called from the entrypoint. ^/
    public static void register() {
        PayloadTypeRegistry.playC2S().register(
                ActivateAbilityPayload.TYPE, ActivateAbilityPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(
                ReleaseAbilityPayload.TYPE, ReleaseAbilityPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(
                MasteryQueryRequest.TYPE, MasteryQueryRequest.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(
                MasteryQueryResponse.TYPE, MasteryQueryResponse.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(
                DefinitionOverlaySync.TYPE, DefinitionOverlaySync.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActivateAbilityPayload.TYPE,
                (payload, context) -> ActivateAbilityPayload.handle(payload, context));
        ServerPlayNetworking.registerGlobalReceiver(ReleaseAbilityPayload.TYPE,
                (payload, context) -> ReleaseAbilityPayload.handle(payload, context));
        ServerPlayNetworking.registerGlobalReceiver(MasteryQueryRequest.TYPE,
                (payload, context) -> MasteryQueryRequest.handle(payload, context));
    }
}

*/
//?}
