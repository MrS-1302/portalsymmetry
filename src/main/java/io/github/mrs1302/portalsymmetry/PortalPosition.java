package io.github.mrs1302.portalsymmetry;

import java.util.UUID;

/**
 * An immutable block position inside a specific world.
 */
public record PortalPosition(UUID worldId, int x, int y, int z) {

    public long distanceSquared(PortalPosition other) {
        long dx = (long) x - other.x;
        long dy = (long) y - other.y;
        long dz = (long) z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }
}
