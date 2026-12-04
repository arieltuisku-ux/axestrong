package app.jer.axon.service;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Basic direct-input controller. Requests may originate on any thread;
 * Minecraft key bindings are only changed during the client tick.
 *
 * This controller is intentionally not exposed to Gemini as an action tool
 * yet. First we establish and test the input lifecycle independently.
 */
public final class ClientMovementController implements MovementController {
    private final AtomicReference<MovementInput> desiredInput =
            new AtomicReference<>(MovementInput.NONE);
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
        desiredInput.set(Objects.requireNonNull(input, "input"));
    }

    @Override
    public void stop() {
        desiredInput.set(MovementInput.NONE);
    }

    @Override
    public MovementInput getDesiredInput() {
        return desiredInput.get();
    }

    @Override
    public String getStatus() {
        MovementInput input = desiredInput.get();
        return "Direct movement input: " + (input.equals(MovementInput.NONE) ? "idle" : input);
    }

    private void applyInput(MinecraftClient client) {
        MovementInput input = desiredInput.get();
        if (client.player == null || client.currentScreen != null) {
            input = MovementInput.NONE;
            desiredInput.set(MovementInput.NONE);
        }

        // Do not overwrite the player's physical keyboard state while the
        // controller is idle. Release keys only when ending a controlled input.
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
    }
}
