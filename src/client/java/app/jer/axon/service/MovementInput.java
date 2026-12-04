package app.jer.axon.service;

/**
 * Desired directional/button state for the local player.
 * This is deliberately separate from Minecraft key bindings so planners
 * can be tested without directly manipulating game objects.
 */
public record MovementInput(
        boolean forward,
        boolean backward,
        boolean left,
        boolean right,
        boolean jump,
        boolean sprint,
        boolean sneak
) {
    public static final MovementInput NONE = new MovementInput(
            false, false, false, false, false, false, false
    );
}
