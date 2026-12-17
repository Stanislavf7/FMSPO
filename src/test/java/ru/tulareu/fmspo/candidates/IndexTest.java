package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IndexTest {

    @Test
    void assignsEveryItemToExactlyOneRegion() {
        Index index = Fixtures.index12();
        Set<Integer> seen = new HashSet<>();
        for (Index.Region region : index.getRegions()) {
            for (Integer itemId : region.getItemIds()) {
                assertTrue(seen.add(itemId));
                assertEquals(region.getRegionId(), index.getRegionOf(itemId));
            }
        }
        assertEquals(index.getCatalogSize(), seen.size());
        assertTrue(index.partitionHolds());
    }

    @Test
    void buildsExpectedPartition() {
        Index index = Fixtures.index12();
        assertEquals(List.of(1, 6), index.getRegions().get(0).getItemIds());
        assertEquals(List.of(2, 3, 4, 5, 8, 9, 10, 11), index.getRegions().get(1).getItemIds());
        assertEquals(List.of(7, 12), index.getRegions().get(2).getItemIds());
    }

    @Test
    void probeReturnsNearestRegions() {
        Index index = Fixtures.index12();
        assertEquals(List.of(3, 1), regionIds(index.probe(new int[] {1, 1}, 2)));
        assertEquals(List.of(3, 1, 2), regionIds(index.probe(new int[] {1, 1}, 3)));
        assertEquals(List.of(), regionIds(index.probe(new int[] {1, 1}, 0)));
    }

    @Test
    void probeKeepsRegionOrderWhenDistancesAreEqual() {
        Index index = new Index(
                List.of(new Item(1, new int[] {0, 0})),
                List.of(new int[] {0, 0}, new int[] {2, 0}));
        assertEquals(List.of(1, 2), regionIds(index.probe(new int[] {1, 0}, 2)));
    }

    @Test
    void distanceIsSquaredEuclidean() {
        Index index = Fixtures.index12();
        assertEquals(0, index.getRegions().get(2).distanceTo(new int[] {1, 1}));
        assertEquals(2, index.getRegions().get(0).distanceTo(new int[] {1, 1}));
        assertEquals(4, index.getRegions().get(1).distanceTo(new int[] {1, 1}));
    }

    @Test
    void unknownItemIsAbsent() {
        Index index = Fixtures.index12();
        assertNull(index.getItem(999));
    }

    @Test
    void regionGettersReturnCopies() {
        Index index = Fixtures.index12();
        Index.Region region = index.getRegions().get(0);
        int[] center = region.getCenter();
        center[0] = 99;
        assertArrayEquals(new int[] {0, 0}, region.getCenter());
        assertThrows(UnsupportedOperationException.class,
                () -> region.getItemIds().add(99));
    }

    @Test
    void duplicateCatalogIdsBreakPartition() {
        Index index = new Index(
                List.of(new Item(1, new int[] {0, 0}), new Item(1, new int[] {1, 1})),
                List.of(new int[] {0, 0}));
        assertEquals(1, index.getCatalogSize());
        assertEquals(List.of(1, 1), index.getRegions().get(0).getItemIds());
        assertFalse(index.partitionHolds());
    }

    @Test
    void emptyCatalogStillHasRegions() {
        Index index = new Index(List.of(), Fixtures.CENTERS);
        assertEquals(0, index.getCatalogSize());
        assertEquals(3, index.getRegions().size());
        assertTrue(index.partitionHolds());
        assertFalse(index.probe(new int[] {0, 0}, 2).isEmpty());
    }

    @Test
    void splitItemBreaksPartition() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 2);
        assertFalse(index.partitionHolds());
    }

    @Test
    void missingItemBreaksPartition() {
        Index index = Fixtures.index12();
        BrokenIndexes.drop(index, 12);
        assertFalse(index.partitionHolds());
    }

    @Test
    void unknownItemBreaksPartition() {
        Index index = Fixtures.index12();
        BrokenIndexes.addGhost(index, 1, 99);
        assertFalse(index.partitionHolds());
    }

    @Test
    void wrongLabelBreaksPartition() {
        Index index = Fixtures.index12();
        BrokenIndexes.moveLabel(index, 1, 2);
        assertFalse(index.partitionHolds());
    }

    private static List<Integer> regionIds(List<Index.Region> regions) {
        return regions.stream().map(Index.Region::getRegionId).toList();
    }
}
