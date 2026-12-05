package app.jer.axon.service;

import app.jer.axon.Axon;
import baritone.api.BaritoneAPI;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Locale;

/**
 * Experimental straight-line X/Z navigation using Axestong's own input and
 * camera control. It deliberately has no pathfinding or obstacle avoidance.
 */
public final class DirectNavigationService {
    private static volatile String status = "Idle";
    private static volatile boolean active;
    private static double targetX;
    private static double targetZ;
    private static double startY;
    private static String startDimension;
    private static long startedAt;
    private static long lastProgressAt;
    private static double bestDistance;
    private static long timeoutMillis;

    private DirectNavigationService() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(DirectNavigationService::tick);
    }

    public static void start(double x, double z, int timeoutSeconds) {
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Target X and Z must be finite numbers.");
        }
        if (timeoutSeconds < 5 || timeoutSeconds > 120) {
            throw new IllegalArgumentException("Timeout must be between 5 and 120 seconds.");
        }
        MinecraftClient.getInstance().execute(() -> startOnClient(x, z, timeoutSeconds));
        status = String.format(Locale.ROOT, "Starting direct navigation to X=%.1f Z=%.1f.", x, z);
    }

    private static void startOnClient(double x, double z, int timeoutSeconds) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            status = "FAILED: Player is not in a loaded world.";
            return;
        }
        if (client.currentScreen != null) {
            status = "FAILED: Close the GUI before direct navigation.";
            return;
        }
        if (BaritoneAPI.getProvider().getPrimaryBaritone().getPathingControlManager()
                .mostRecentInControl().map(process -> process.isActive()).orElse(false)) {
            status = "FAILED: Baritone is active. Stop it before using Axestong direct navigation.";
            return;
        }
        if (player.isSwimming() || player.isTouchingWater() || player.isFallFlying()) {
            status = "FAILED: Direct navigation v1 only supports ordinary ground movement, not swimming or elytra flight.";
            return;
        }

        MovementControllerService.stop();
        targetX = x;
        targetZ = z;
        startY = player.getY();
        startDimension = player.getWorld().getRegistryKey().getValue().toString();
        startedAt = System.currentTimeMillis();
        lastProgressAt = startedAt;
        bestDistance = horizontalDistance(player.getX(), player.getZ());
        timeoutMillis = timeoutSeconds * 1000L;
        active = bestDistance > 1.0;
        status = active
                ? String.format(Locale.ROOT, "RUNNING: direct navigation to X=%.1f Z=%.1f; initial distance %.1f blocks.", x, z, bestDistance)
                : String.format(Locale.ROOT, "ARRIVED: already within 1 block of X=%.1f Z=%.1f.", x, z);
    }

    public static void stop() {
        MinecraftClient.getInstance().execute(() -> finish("STOPPED: direct navigation was stopped by request."));
    }

    public static String getStatus() {
        return status;
    }

    private static void tick(MinecraftClient client) {
        if (!active) return;
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            finish("FAILED: Player or world became unavailable.");
            return;
        }
        if (client.currentScreen != null) {
            finish("STOPPED: a GUI opened; direct navigation released its controls.");
            return;
        }
        String dimension = player.getWorld().getRegistryKey().getValue().toString();
        if (!dimension.equals(startDimension)) {
            finish("STOPPED: dimension changed during direct navigation.");
            return;
        }
        if (Math.abs(player.getY() - startY) > 2.5) {
            finish("STOPPED: vertical position changed by more than 2.5 blocks; v1 only handles relatively flat ground.");
            return;
        }
        if (player.isSwimming() || player.isTouchingWater() || player.isFallFlying()) {
            finish("STOPPED: unsupported movement state detected.");
            return;
        }

        double dx = targetX - player.getX();
        double dz = targetZ - player.getZ();
        double distance = Math.hypot(dx, dz);
        if (distance <= 1.0) {
            finish(String.format(Locale.ROOT, "ARRIVED: verified within 1 block. Final position X=%.2f Y=%.2f Z=%.2f; target X=%.2f Z=%.2f.",
                    player.getX(), player.getY(), player.getZ(), targetX, targetZ));
            return;
        }

        long now = System.currentTimeMillis();
        if (now - startedAt > timeoutMillis) {
            finish(String.format(Locale.ROOT, "TIMEOUT: target not reached. Current position X=%.2f Y=%.2f Z=%.2f; remaining distance %.1f blocks.",
                    player.getX(), player.getY(), player.getZ(), distance));
            return;
        }
        if (distance < bestDistance - 0.15) {
            bestDistance = distance;
            lastProgressAt = now;
        } else if (now - lastProgressAt > 4000) {
            finish(String.format(Locale.ROOT, "NO PROGRESS: stopped because distance did not improve for 4 seconds. Current position X=%.2f Y=%.2f Z=%.2f; remaining distance %.1f blocks.",
                    player.getX(), player.getY(), player.getZ(), distance));
            return;
        }

        // Minecraft yaw: X=-sin(yaw), Z=cos(yaw).
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float yawError = wrapDegrees(desiredYaw - player.getYaw());
        float turn = Math.max(-5.0f, Math.min(5.0f, yawError));
        player.setYaw(player.getYaw() + turn);

        boolean aligned = Math.abs(yawError) < 28.0f;
        MovementControllerService.getController().setInput(
                new MovementInput(aligned, false, false, false, false, false, false)
        );
        status = String.format(Locale.ROOT,
                "RUNNING: distance %.1f blocks; current X=%.1f Z=%.1f; heading error %.1f degrees.",
                distance, player.getX(), player.getZ(), yawError);
    }

    private static double horizontalDistance(double x, double z) {
        return Math.hypot(targetX - x, targetZ - z);
    }

    private static float wrapDegrees(float angle) {
        angle %= 360.0f;
        if (angle >= 180.0f) angle -= 360.0f;
        if (angle < -180.0f) angle += 360.0f;
        return angle;
    }

    private static void finish(String result) {
        active = false;
        MovementControllerService.stop();
        status = result;
        Axon.LOGGER.info("Direct navigation: {}", result);
    }
}
