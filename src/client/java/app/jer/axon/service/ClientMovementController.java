package app.jer.axon.service;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Basic direct-input controller. Requests may originate on any thread;
 * Minecraft key bindings are only changed during the client tick.
 */
public final class ClientMovementController implements MovementController {
    private final AtomicReference<MovementInput> desiredInput =
            new AtomicReference<>(MovementInput.NONE);
    private final AtomicInteger remainingTicks = new AtomicInteger(0);
    private volatile boolean initialized;
    // Accessed only from the client tick callback.
    private MovementInput lastAppliedInput = MovementInput.NONE;

    public void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        ClientTickEvents.END_CLIENT_TICK.register(this::applyInput);
    }

    @Override
    public void setInput(MovementInput input) {
        remainingTicks.set(0);
        desiredInput.set(Objects.requireNonNull(input, "input"));
    }

    /**
     * Applies one bounded input for the requested number of client ticks.
     * The hard limit is enforced here as well as by the exposed tool.
     */
    public void startTimedInput(MovementInput input, int ticks) {
        Objects.requireNonNull(input, "input");
        if (input.equals(MovementInput.NONE)) {
            throw new IllegalArgumentException("A timed movement test needs a non-empty input");
        }
        if (ticks < 1 || ticks > 20) {
            throw new IllegalArgumentException("Movement test duration must be between 1 and 20 ticks");
        }
        remainingTicks.set(ticks);
        desiredInput.set(input);
    }

    @Override
    public void stop() {
        remainingTicks.set(0);
        desiredInput.set(MovementInput.NONE);
    }

    @Override
    public MovementInput getDesiredInput() {
        return desiredInput.get();
    }

    @Override
    public String getStatus() {
        MovementInput input = desiredInput.get();
        int ticks = remainingTicks.get();
        return "Direct movement input: " + (input.equals(MovementInput.NONE)
                ? "idle"
                : input + (ticks > 0 ? " (" + ticks + " ticks remaining)" : ""));
    }

    private void applyInput(MinecraftClient client) {
        MovementInput input = desiredInput.get();
        if (client.player == null || client.currentScreen != null) {
            input = MovementInput.NONE;
            desiredInput.set(MovementInput.NONE);
            remainingTicks.set(0);
        }

        // Do not overwrite physical keyboard state while the controller is idle.
        if (input.equals(MovementInput.NONE) && lastAppliedInput.equals(MovementInput.NONE)) {
            return;
        }

        client.options.forwardKey.setPressed(input.forward());
        client.options.backKey.setPressed(input.backward());
        client.options.leftKey.setPressed(input.left());
        client.options.rightKey.setPressed(input.right());
        client.options.jumpKey.setPressed(input.jump());
        client.options.sprintKey.setPressed(input.sprint());
        client.options.sneakKey.setPressed(input.sneak());
        lastAppliedInput = input;

        // Release on the tick after the requested number of movement ticks.
        int remaining = remainingTicks.get();
        if (remaining > 0 && remainingTicks.decrementAndGet() == 0) {
            desiredInput.set(MovementInput.NONE);
        }
    }
}
