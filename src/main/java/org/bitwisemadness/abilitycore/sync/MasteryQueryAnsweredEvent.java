//? if neoforge {
package org.bitwisemadness.abilitycore.sync;

import net.neoforged.bus.api.Event;

/**
 * Posted on the client when a {@link MasteryQueryResponse} arrives
 * (REQ-CORE-12): display code (menus, tabs, overlays) reads the snapshot
 * from here. Fired only for an explicit request - core never pushes
 * mastery state (docs/sync.md).
 */
public final class MasteryQueryAnsweredEvent extends Event {

    private final MasteryQueryResponse response;

    public MasteryQueryAnsweredEvent(MasteryQueryResponse response) {
        this.response = response;
    }

    /** The arrived snapshot. */
    public MasteryQueryResponse response() {
        return response;
    }
}
//?} elif forge {
/*
package org.bitwisemadness.abilitycore.sync;

import net.minecraftforge.eventbus.api.Event;

/^*
 * Posted on the client when a {@link MasteryQueryResponse} arrives
 * (REQ-CORE-12): display code (menus, tabs, overlays) reads the snapshot
 * from here. Fired only for an explicit request - core never pushes
 * mastery state (docs/sync.md).
 ^/
public final class MasteryQueryAnsweredEvent extends Event {

    private final MasteryQueryResponse response;

    public MasteryQueryAnsweredEvent(MasteryQueryResponse response) {
        this.response = response;
    }

    /^* The arrived snapshot. ^/
    public MasteryQueryResponse response() {
        return response;
    }
}

*/
//?} elif fabric {
/*
package org.bitwisemadness.abilitycore.sync;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/^*
 * The fabric twin of the spec arms' answered event (REQ-CORE-12): the
 * same constructor and accessor, dispatched through a fabric-api event
 * instead of the game bus. The response's client receiver builds the
 * event and fires the invoker on the client thread - display code
 * registers a {@link Listener} at init and reads the snapshot from the
 * event's accessor, exactly like the spec arms' bus subscriber.
 ^/
public final class MasteryQueryAnsweredEvent {

    /^* The fabric dispatch: one callback per display consumer. ^/
    public static final Event<Listener> EVENT = EventFactory.createArrayBacked(
            Listener.class, listeners -> event -> {
                for (Listener listener : listeners) {
                    listener.onAnswered(event);
                }
            });

    /^* The fabric subscriber shape (the spec arms' bus subscription). ^/
    @FunctionalInterface
    public interface Listener {
        void onAnswered(MasteryQueryAnsweredEvent event);
    }

    private final MasteryQueryResponse response;

    public MasteryQueryAnsweredEvent(MasteryQueryResponse response) {
        this.response = response;
    }

    /^* The arrived snapshot. ^/
    public MasteryQueryResponse response() {
        return response;
    }
}

*/
//?}
