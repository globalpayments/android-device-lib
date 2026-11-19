package com.globalpayments.library.terminals.puck1000;

/**
 * Holds the opt-in switch for the beep the payment SDK plays by itself on a card read.
 *
 * <p>The SDK raises an audio event, hands it to this library, and plays its own beep afterwards
 * unless the event is claimed. {@link Puck1000Device} owns the public switch while
 * {@link Puck1000Controller} handles the event, so the state is held here where both can reach it.
 * It is static because the event is raised from deep inside the SDK, after the controller has been
 * built, and must be answered synchronously on the SDK's own thread.
 */
final class DefaultBeepPolicy {

    private static volatile boolean defaultBeepEnabled = false;

    private DefaultBeepPolicy() {
    }

    static void setDefaultBeepEnabled(boolean enabled) {
        defaultBeepEnabled = enabled;
    }

    static boolean isDefaultBeepEnabled() {
        return defaultBeepEnabled;
    }
}
