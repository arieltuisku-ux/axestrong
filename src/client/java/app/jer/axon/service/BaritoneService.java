package app.jer.axon.service;

import app.jer.axon.Axon;
import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.cache.IWaypoint;
import baritone.api.cache.IWaypointCollection;
import baritone.api.cache.Waypoint;
import baritone.api.pathing.goals.Goal;
import baritone.api.process.IBaritoneProcess;
import baritone.api.utils.BetterBlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class BaritoneService {
    private static final IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
    // Retain the exact goal Axon most recently requested so completion can be
    // verified against the player's actual feet position, not process inactivity.
    private static volatile Goal lastRequestedGoal = null;

    public static void initialize() {
        Settings settings = BaritoneAPI.getSettings();
        settings.allowInventory.value = true;
        settings.assumeExternalAutoTool.value = true;
        settings.allowDownward.value = false;
        settings.avoidance.value = true;
        settings.rightClickContainerOnArrival.value = false;
        settings.freeLook.value = false;
        settings.randomLooking.value = 0D;
        settings.randomLooking113.value = 0D;
        settings.renderGoalAnimated.value = false;
    }

    public static String getTextStatus() {
        IBaritoneProcess process = baritone.getPathingControlManager().mostRecentInControl().orElse(null);
        String processStatus = (process == null || !process.isActive())
                ? "Idle"
                : "Active, current process: " + process.displayName();

        String waypoints = getAllWaypoints().stream()
                .map(waypoint -> String.format(
                        "%s: XYZ %s %s %s",
                        waypoint.getName(),
                        waypoint.getLocation().x,
                        waypoint.getLocation().y,
                        waypoint.getLocation().z
                ))
                .collect(Collectors.joining(", "));
        if (waypoints.isEmpty()) {
            waypoints = "No waypoints";
        }

        return String.format(
                """
                        Baritone status: %s
                        Baritone waypoints: %s""",
                processStatus,
                waypoints

        );
    }

    public static boolean isActive() {
        IBaritoneProcess process = baritone.getPathingControlManager().mostRecentInControl().orElse(null);
        return process != null && process.isActive();
    }

    public static BetterBlockPos getPlayerPos() {
        return baritone.getPlayerContext().playerFeet();
    }

    public static void stop() {
        baritone.getPathingBehavior().cancelEverything();
    }

    /**
     * Returns a factual completion report for the last custom navigation goal.
     * An inactive Baritone process is not, by itself, proof of arrival.
     */
    public static String getNavigationCompletionStatus() {
        Goal goal = lastRequestedGoal;
        if (goal == null) {
            return "Baritone is no longer active. No tracked navigation goal is available, so task success cannot be inferred from inactivity.";
        }

        BetterBlockPos playerPos = getPlayerPos();
        if (playerPos == null) {
            return "Baritone is no longer active, but the player's position is unavailable. Destination arrival could not be verified.";
        }

        if (goal.isInGoal(playerPos)) {
            return "NAVIGATION VERIFIED: The player's current position " + playerPos
                    + " satisfies the requested goal " + goal + ".";
        }

        return "NAVIGATION NOT VERIFIED: Baritone is no longer active, but the player is at "
                + playerPos + " and has NOT reached the requested goal " + goal
                + ". The process may have failed, been interrupted, or stopped early.";
    }

    public static void mine(String[] blocks, int quantity) {
        lastRequestedGoal = null;
        try {
            baritone.getMineProcess().mineByName(quantity, blocks);
        } catch (IllegalStateException e) {
            Axon.LOGGER.warn(
                    "Got that weird IllegalStateException when trying to mine, but it's probably fine",
                    e
            );
        }
    }

    public static void explore(int x, int z) {
        lastRequestedGoal = null;
        baritone.getExploreProcess().explore(x, z);
    }

    public static void farm(int range, @Nullable BlockPos origin) {
        lastRequestedGoal = null;
        baritone.getFarmProcess().farm(range, origin);
    }

    public static void follow(Predicate<Entity> filter) {
        lastRequestedGoal = null;
        baritone.getFollowProcess().follow(filter);
    }

    public static void customGoal(Goal goal) {
        lastRequestedGoal = goal;
        baritone.getCustomGoalProcess().setGoalAndPath(goal);
    }

    public static IWaypointCollection waypointCollection() {
        return baritone.getWorldProvider().getCurrentWorld().getWaypoints();
    }

    public static Set<IWaypoint> getAllWaypoints() {
        return waypointCollection().getByTag(IWaypoint.Tag.USER);
    }

    public static @Nullable IWaypoint getWaypoint(String name) {
        Set<IWaypoint> waypoints = getAllWaypoints();
        Optional<IWaypoint> matchingWaypoint = waypoints.stream()
                .filter(waypoint -> waypoint.getName().equals(name))
                .findFirst();
        return matchingWaypoint.orElse(null);
    }

    public static @Nullable BetterBlockPos getWaypointPos(String name) {
        IWaypoint waypoint = getWaypoint(name);
        if (waypoint != null) {
            return waypoint.getLocation();
        }
        return null;
    }

    public static void removeWaypoint(String name) {
        Set<IWaypoint> waypoints = getAllWaypoints();
        Optional<IWaypoint> matchingWaypoint = waypoints.stream()
                .filter(waypoint -> waypoint.getName().equals(name))
                .findFirst();
        matchingWaypoint.ifPresent(iWaypoint -> waypointCollection().removeWaypoint(iWaypoint));
    }

    public static void addWaypoint(String name, BlockPos pos) {
        removeWaypoint(name);
        waypointCollection().addWaypoint(new Waypoint(name, IWaypoint.Tag.USER, BetterBlockPos.from(pos)));
    }
}
