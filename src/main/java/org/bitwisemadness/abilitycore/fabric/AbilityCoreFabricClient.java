//? if fabric {
/*package org.bitwisemadness.abilitycore.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/^*
 * The fabric client entrypoint (phase 2t): registers the S2C receivers.
 * Fabric's client receiver registry is client-only code, so the
 * registration lives here and not in the common entrypoint - the
 * addon's waypoint hop lesson (a common-side S2C receiver registration
 * crashes a dedicated server). The codecs themselves register from the
 * common registrar; only the handlers are client-side.
 ^/
public final class AbilityCoreFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // The definition-overlay push (login and reload): install the
        // server's merged map so client display reads what the server
        // charges against.
        ClientPlayNetworking.registerGlobalReceiver(
                org.bitwisemadness.abilitycore.sync.DefinitionOverlaySync.TYPE,
                (payload, context) -> org.bitwisemadness.abilitycore.sync.DefinitionOverlaySync
                        .handle(payload, context));
        // The solicited mastery answer (REQ-CORE-12): fire the answered
        // event for display code.
        ClientPlayNetworking.registerGlobalReceiver(
                org.bitwisemadness.abilitycore.sync.MasteryQueryResponse.TYPE,
                (payload, context) -> org.bitwisemadness.abilitycore.sync.MasteryQueryResponse
                        .handle(payload, context));
    }
}

*///?}
