package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ColdStartQueryTest {

    @Test
    void exposesParameters() {
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7, 11);
        assertEquals(2, query.getNprobe());
        assertEquals(4, query.getBudget());
        assertEquals(1, query.getQuotaPerRegion());
        assertEquals(Set.of(7, 11), query.getBlocked());
        assertArrayEquals(new int[] {1, 1}, query.getFeatures());
        assertTrue(query.hasBlocked());
    }

    @Test
    void filtersBlockedItems() {
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7);
        assertFalse(query.isAllowed(7));
        assertTrue(query.isAllowed(1));
    }

    @Test
    void emptyBlockedSetIsReported() {
        assertFalse(Fixtures.query(2, 4, 1).hasBlocked());
    }

    @Test
    void featuresAndBlockedSetAreCopied() {
        int[] features = {1, 1};
        Set<Integer> blocked = new java.util.HashSet<>(Set.of(7));
        ColdStartQuery query = new ColdStartQuery(features, 2, 4, 1, blocked);
        features[0] = 9;
        blocked.add(1);
        assertArrayEquals(new int[] {1, 1}, query.getFeatures());
        assertEquals(Set.of(7), query.getBlocked());
    }

    @Test
    void returnedFeaturesAreCopied() {
        ColdStartQuery query = Fixtures.query(2, 4, 1);
        int[] features = query.getFeatures();
        features[0] = 9;
        assertArrayEquals(new int[] {1, 1}, query.getFeatures());
    }

    @Test
    void blockedSetIsUnmodifiable() {
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7);
        assertThrows(UnsupportedOperationException.class, () -> query.getBlocked().add(1));
    }
}
