package io.github.mrs1302.portalsymmetry;

/**
 * A remembered trip: standing in {@code trigger} should lead to {@code target}.
 */
public record PortalLink(PortalPosition trigger, PortalPosition target) {
}
