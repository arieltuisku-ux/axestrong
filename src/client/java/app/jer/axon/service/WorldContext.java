package app.jer.axon.service;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * Captures a bounded, immutable snapshot of the local player.
 * Minecraft objects are read only on the client thread; callers on other
 * threads are marshalled onto it and wait for a short, bounded period.
 */
public final class WorldContext {
    private static final long SNAPSHOT_TIMEOUT_SECONDS = 3;

    private WorldContext() {
    }

    public static PlayerState getPlayerState() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            throw new IllegalStateException("Minecraft client is unavailable");
        }

        if (client.isOnThread()) {
            return captureOnClientThread(client);
        }

        CompletableFuture<PlayerState> result = new CompletableFuture<>();
        client.execute(() -> {
            try {
                result.complete(captureOnClientThread(client));
            } catch (Throwable throwable) {
                result.completeExceptionally(throwable);
            }
        });

        try {
            return result.get(SNAPSHOT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading player state", exception);
        } catch (ExecutionException exception) {
            throw new IllegalStateException("Could not read player state", exception.getCause());
        } catch (TimeoutException exception) {
            throw new IllegalStateException("Timed out waiting for Minecraft player state", exception);
        }
    }

    private static PlayerState captureOnClientThread(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            throw new IllegalStateException("Player is not in a world");
        }

        Map<String, Integer> inventoryCounts = new TreeMap<>();
        for (int slot = 0; slot < 36; slot++) {
            addStack(inventoryCounts, player.getInventory().getStack(slot));
        }

        String inventory = inventoryCounts.isEmpty()
                ? "Empty"
                : inventoryCounts.entrySet().stream()
                        .map(entry -> entry.getValue() + "x " + entry.getKey())
                        .collect(Collectors.joining(", "));

        StringBuilder armorBuilder = new StringBuilder();
        for (ItemStack armorStack : player.getArmorItems()) {
            if (!armorBuilder.isEmpty()) {
                armorBuilder.append(", ");
            }
            armorBuilder.append(describeStack(armorStack));
        }
        String armor = armorBuilder.isEmpty() ? "None" : armorBuilder.toString();

        return new PlayerState(
                player.getName().getString(),
                player.getWorld().getRegistryKey().getValue().toString(),
                player.getX(), player.getY(), player.getZ(),
                player.getYaw(), player.getPitch(),
                player.getVelocity().x, player.getVelocity().y, player.getVelocity().z,
                player.isOnGround(), player.isSprinting(), player.isSneaking(),
                player.isSwimming(), player.isTouchingWater(),
                player.getHealth(), player.getMaxHealth(),
                player.getHungerManager().getFoodLevel(),
                player.getHungerManager().getSaturationLevel(),
                player.getInventory().selectedSlot,
                describeStack(player.getMainHandStack()),
                describeStack(player.getOffHandStack()),
                armor,
                inventory
        );
    }

    private static void addStack(Map<String, Integer> counts, ItemStack stack) {
        if (!stack.isEmpty()) {
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            counts.merge(itemId, stack.getCount(), Integer::sum);
        }
    }

    private static String describeStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "Empty";
        }
        return stack.getCount() + "x " + Registries.ITEM.getId(stack.getItem());
    }

    public record PlayerState(
            String username,
            String dimension,
            double x, double y, double z,
            float yaw, float pitch,
            double velocityX, double velocityY, double velocityZ,
            boolean onGround,
            boolean sprinting,
            boolean sneaking,
            boolean swimming,
            boolean touchingWater,
            float health,
            float maxHealth,
            int hunger,
            float saturation,
            int selectedHotbarSlot,
            String mainHand,
            String offHand,
            String armor,
            String inventory
    ) {
        public String toPromptText() {
            return String.format(
                    """
                            Player: %s
                            Dimension: %s
                            Position: %.2f, %.2f, %.2f
                            Camera orientation: yaw=%.1f°, pitch=%.1f°
                            Velocity: %.3f, %.3f, %.3f
                            Movement state: onGround=%s, sprinting=%s, sneaking=%s, swimming=%s, inWater=%s
                            Health: %.1f/%.1f
                            Hunger: %d/20 (saturation %.1f)
                            Selected hotbar slot: %d
                            Main hand: %s
                            Off hand: %s
                            Armor (boots to helmet): %s
                            Inventory contents: %s""",
                    username, dimension, x, y, z,
                    yaw, pitch,
                    velocityX, velocityY, velocityZ,
                    onGround, sprinting, sneaking, swimming, touchingWater,
                    health, maxHealth, hunger, saturation,
                    selectedHotbarSlot, mainHand, offHand, armor, inventory
            );
        }
    }
}
