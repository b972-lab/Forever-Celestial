package dev.forever.celestial;

import java.util.function.Consumer;

final class ClientSignals {
    static Consumer<ForeverCelestial.Signal> listener = signal -> {};
    static void accept(ForeverCelestial.Signal signal) {
        listener.accept(signal);
    }

    private ClientSignals() {}
}
