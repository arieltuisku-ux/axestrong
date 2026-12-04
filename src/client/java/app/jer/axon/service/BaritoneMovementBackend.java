package app.jer.axon.service;

import baritone.api.pathing.goals.GoalBlock;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;

public final class BaritoneMovementBackend implements MovementBackend {
    @Override
    public String getName() {
        return "Baritone";
    }

    @Override
    public void navigateTo(BlockPos destination) {
        Objects.requireNonNull(destination, "destination");
        BaritoneService.customGoal(new GoalBlock(destination.getX(), destination.getY(), destination.getZ()));
    }

    @Override
    public void stop() {
        BaritoneService.stop();
    }

    @Override
    public boolean isActive() {
        return BaritoneService.isActive();
    }
}
