package io.github.mrs1302.portalsymmetry;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Redirects portal travel so that going back through the portal you arrived in
 * returns you to the portal you originally left from.
 */
final class PortalListener implements Listener {

    private static final int PORTAL_SCAN_RADIUS = 4;
    private static final int EXIT_SEARCH_RADIUS = 2;

    private final PortalSymmetryPlugin plugin;
    private final Map<UUID, PortalPosition> pendingSources = new HashMap<>();

    PortalListener(PortalSymmetryPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void redirectToLinkedPortal(PlayerPortalEvent event) {
        if (!plugin.isFeatureEnabled()) {
            return;
        }

        if (event.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) {
            return;
        }

        Location destination = event.getTo();
        if (destination == null || !isOverworldNetherPair(event.getFrom().getWorld(), destination.getWorld())) {
            return;
        }

        Optional<PortalPosition> sourcePortal = findPortal(event.getFrom());
        if (sourcePortal.isEmpty()) {
            return;
        }

        Player player = event.getPlayer();
        PortalPosition source = sourcePortal.get();
        pendingSources.put(player.getUniqueId(), source);

        Optional<PortalPosition> linked = plugin.getStore().find(player, source);
        if (linked.isEmpty()) {
            return;
        }

        Optional<Location> exit = resolveExit(linked.get(), destination.getWorld());
        if (exit.isEmpty()) {
            return;
        }

        Location target = exit.get();
        target.setYaw(destination.getYaw());
        target.setPitch(destination.getPitch());

        event.setTo(target);
        event.setSearchRadius(EXIT_SEARCH_RADIUS);
        event.setCanCreatePortal(false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void rememberArrival(PlayerPortalEvent event) {
        Player player = event.getPlayer();
        PortalPosition source = pendingSources.remove(player.getUniqueId());
        Location destination = event.getTo();

        if (!plugin.isFeatureEnabled() || source == null || event.isCancelled() || destination == null
                || !isOverworldNetherPair(event.getFrom().getWorld(), destination.getWorld())) {
            return;
        }

        UUID expectedWorld = destination.getWorld().getUID();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !player.getWorld().getUID().equals(expectedWorld)) {
                return;
            }

            findPortal(player.getLocation()).ifPresent(arrival -> {
                if (arrival.equals(source)) {
                    return;
                }
                plugin.getStore().store(player, arrival, source);
            });
        });
    }

    private Optional<Location> resolveExit(PortalPosition target, World expectedWorld) {
        if (!target.worldId().equals(expectedWorld.getUID())) {
            return Optional.empty();
        }

        World world = plugin.getServer().getWorld(target.worldId());
        if (world == null) {
            return Optional.empty();
        }

        Block block = world.getBlockAt(target.x(), target.y(), target.z());
        if (block.getType() != Material.NETHER_PORTAL) {
            return Optional.empty();
        }

        return Optional.of(block.getLocation());
    }

    private static boolean isOverworldNetherPair(World source, World destination) {
        if (source == null || destination == null) {
            return false;
        }
        World.Environment from = source.getEnvironment();
        World.Environment to = destination.getEnvironment();
        return from == World.Environment.NORMAL && to == World.Environment.NETHER
                || from == World.Environment.NETHER && to == World.Environment.NORMAL;
    }

    private static Optional<PortalPosition> findPortal(Location location) {
        World world = location.getWorld();
        if (world == null) {
            return Optional.empty();
        }

        Block closest = null;
        int closestDistance = Integer.MAX_VALUE;

        for (int dx = -PORTAL_SCAN_RADIUS; dx <= PORTAL_SCAN_RADIUS; dx++) {
            for (int dy = -PORTAL_SCAN_RADIUS; dy <= PORTAL_SCAN_RADIUS; dy++) {
                for (int dz = -PORTAL_SCAN_RADIUS; dz <= PORTAL_SCAN_RADIUS; dz++) {
                    int distance = dx * dx + dy * dy + dz * dz;
                    if (distance > PORTAL_SCAN_RADIUS * PORTAL_SCAN_RADIUS || distance >= closestDistance) {
                        continue;
                    }

                    Block block = world.getBlockAt(
                            location.getBlockX() + dx,
                            location.getBlockY() + dy,
                            location.getBlockZ() + dz);

                    if (block.getType() == Material.NETHER_PORTAL) {
                        closest = block;
                        closestDistance = distance;
                    }
                }
            }
        }

        if (closest == null) {
            return Optional.empty();
        }
        return Optional.of(new PortalPosition(closest.getWorld().getUID(), closest.getX(), closest.getY(), closest.getZ()));
    }
}
