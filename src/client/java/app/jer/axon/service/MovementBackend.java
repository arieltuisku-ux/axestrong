package app.jer.axon.service;

import net.minecraft.util.math.BlockPos;

/**
 * Navigation backend boundary. Baritone is the first implementation;
 * Axon's own navigation engine can implement this interface later.
 */
public interface MovementBackend {
    String getName();

    void navigateTo(BlockPos destination);

    void stop();

    boolean isActive();
}
