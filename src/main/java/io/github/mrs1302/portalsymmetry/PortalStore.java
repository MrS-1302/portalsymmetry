package io.github.mrs1302.portalsymmetry;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Stores portal links in the player's persistent data container, so they survive
 * restarts, respawns and dimension changes without touching any database.
 */
final class PortalStore {

    private static final int FORMAT_VERSION = 1;
    private static final int BYTES_PER_POSITION = Long.BYTES * 2 + Integer.BYTES * 3;
    private static final int BYTES_PER_LINK = BYTES_PER_POSITION * 2;
    private static final int HEADER_BYTES = Integer.BYTES * 2;

    private final Plugin plugin;
    private final NamespacedKey key;
    private final int matchDistanceSquared;
    private final int maxLinks;

    PortalStore(Plugin plugin, int matchDistance, int maxLinks) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "portal_links");
        this.matchDistanceSquared = matchDistance * matchDistance;
        this.maxLinks = maxLinks;
    }

    Optional<PortalPosition> find(Player player, PortalPosition trigger) {
        return find(read(player), trigger, matchDistanceSquared).map(PortalLink::target);
    }

    void store(Player player, PortalPosition trigger, PortalPosition target) {
        List<PortalLink> links = read(player);
        replace(links, new PortalLink(trigger, target), matchDistanceSquared, maxLinks);
        write(player, links);
    }

    void clear(Player player) {
        player.getPersistentDataContainer().remove(key);
    }

    int size(Player player) {
        return read(player).size();
    }

    private void write(Player player, List<PortalLink> links) {
        player.getPersistentDataContainer().set(key, PersistentDataType.BYTE_ARRAY, encode(links));
    }

    private List<PortalLink> read(Player player) {
        byte[] data = player.getPersistentDataContainer().get(key, PersistentDataType.BYTE_ARRAY);
        if (data == null) {
            return new ArrayList<>();
        }

        try {
            return decode(data);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Discarding unreadable portal data of " + player.getName(), e);
            player.getPersistentDataContainer().remove(key);
            return new ArrayList<>();
        }
    }

    static Optional<PortalLink> find(List<PortalLink> links, PortalPosition trigger, int maxDistanceSquared) {
        return links.stream()
                .filter(link -> link.trigger().worldId().equals(trigger.worldId()))
                .filter(link -> link.trigger().distanceSquared(trigger) <= maxDistanceSquared)
                .findFirst();
    }

    static void replace(List<PortalLink> links, PortalLink replacement, int maxDistanceSquared, int maxLinks) {
        find(links, replacement.trigger(), maxDistanceSquared).ifPresent(links::remove);
        links.add(replacement);
        while (links.size() > maxLinks) {
            links.removeFirst();
        }
    }

    static byte[] encode(List<PortalLink> links) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(HEADER_BYTES + links.size() * BYTES_PER_LINK);
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(FORMAT_VERSION);
            out.writeInt(links.size());
            for (PortalLink link : links) {
                writePosition(out, link.trigger());
                writePosition(out, link.target());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not encode portal data", e);
        }
        return bytes.toByteArray();
    }

    static List<PortalLink> decode(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IOException("Unsupported portal data version " + version);
            }

            int count = in.readInt();
            int available = data.length - HEADER_BYTES;
            if (count < 0 || count > available / BYTES_PER_LINK) {
                throw new IOException("Invalid portal link count " + count);
            }

            List<PortalLink> links = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                links.add(new PortalLink(readPosition(in), readPosition(in)));
            }
            if (in.available() != 0) {
                throw new IOException("Trailing bytes in portal data");
            }
            return links;
        }
    }

    private static void writePosition(DataOutputStream out, PortalPosition position) throws IOException {
        out.writeLong(position.worldId().getMostSignificantBits());
        out.writeLong(position.worldId().getLeastSignificantBits());
        out.writeInt(position.x());
        out.writeInt(position.y());
        out.writeInt(position.z());
    }

    private static PortalPosition readPosition(DataInputStream in) throws IOException {
        var worldId = new java.util.UUID(in.readLong(), in.readLong());
        return new PortalPosition(worldId, in.readInt(), in.readInt(), in.readInt());
    }
}
