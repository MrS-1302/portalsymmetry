package io.github.mrs1302.portalsymmetry;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalStoreTest {

    private static final UUID OVERWORLD = UUID.randomUUID();
    private static final UUID NETHER = UUID.randomUUID();

    private static PortalPosition overworld(int x, int y, int z) {
        return new PortalPosition(OVERWORLD, x, y, z);
    }

    private static PortalPosition nether(int x, int y, int z) {
        return new PortalPosition(NETHER, x, y, z);
    }

    @Test
    void roundTripsThroughEncoding() throws Exception {
        List<PortalLink> links = List.of(
                new PortalLink(overworld(10, 64, 20), nether(1, 64, 2)),
                new PortalLink(nether(1, 64, 2), overworld(10, 64, 20)));

        assertEquals(links, PortalStore.decode(PortalStore.encode(links)));
    }

    @Test
    void encodesEmptyList() throws Exception {
        assertTrue(PortalStore.decode(PortalStore.encode(List.of())).isEmpty());
    }

    @Test
    void rejectsTruncatedData() {
        byte[] data = PortalStore.encode(List.of(new PortalLink(overworld(0, 0, 0), nether(0, 0, 0))));
        byte[] truncated = new byte[data.length - 1];

        System.arraycopy(data, 0, truncated, 0, truncated.length);

        assertThrows(Exception.class, () -> PortalStore.decode(truncated));
    }

    @Test
    void rejectsUnknownFormatVersion() {
        byte[] data = PortalStore.encode(List.of());
        data[3] = (byte) 99;

        assertThrows(Exception.class, () -> PortalStore.decode(data));
    }

    @Test
    void findsLinkWithinMatchingDistanceOnly() {
        List<PortalLink> links = new ArrayList<>();
        links.add(new PortalLink(overworld(0, 64, 0), nether(0, 64, 0)));

        Optional<PortalLink> near = PortalStore.find(links, overworld(3, 64, 0), 16);
        Optional<PortalLink> far = PortalStore.find(links, overworld(5, 64, 0), 16);

        assertTrue(near.isPresent());
        assertTrue(far.isEmpty());
    }

    @Test
    void doesNotMatchAcrossWorlds() {
        List<PortalLink> links = List.of(new PortalLink(overworld(0, 64, 0), nether(0, 64, 0)));

        assertTrue(PortalStore.find(links, nether(0, 64, 0), 16).isEmpty());
    }

    @Test
    void replacesExistingLinkForTheSamePortal() {
        List<PortalLink> links = new ArrayList<>();
        PortalLink first = new PortalLink(overworld(0, 64, 0), nether(0, 64, 0));
        PortalLink second = new PortalLink(overworld(2, 64, 0), nether(8, 64, 0));

        PortalStore.replace(links, first, 16, 32);
        PortalStore.replace(links, second, 16, 32);

        assertEquals(List.of(second), links);
    }

    @Test
    void dropsOldestLinksBeyondCapacity() {
        List<PortalLink> links = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            PortalStore.replace(links, new PortalLink(overworld(i * 100, 64, 0), nether(i * 10, 64, 0)), 16, 3);
        }

        assertEquals(3, links.size());
        assertEquals(overworld(200, 64, 0), links.getFirst().trigger());
    }
}
