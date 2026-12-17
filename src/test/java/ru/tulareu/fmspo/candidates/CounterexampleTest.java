package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CounterexampleTest {

    @Test
    void quotaCounterexampleIsDetectedAsS2() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7);
        List<Item> defective = DefectiveSelectors.withoutQuota(index, query);

        assertEquals(List.of(1, 6, 12), Fixtures.ids(defective));
        assertMessage("S2", defective, index, query);

        assertMessage("S2", List.of(index.getItem(1), index.getItem(6)), index, query);
        assertTrue(Fixtures.ids(new CandidateSelector(index).select(query)).equals(List.of(1, 12)));
    }

    @Test
    void blockedCounterexampleIsDetectedAsS1() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        List<Item> defective = DefectiveSelectors.withoutBlockedFilter(index, query);

        assertTrue(Fixtures.ids(defective).contains(7));
        assertMessage("S1", defective, index, query);
    }

    @Test
    void duplicateCounterexampleIsDetectedAsI2() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 3);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        List<Item> defective = DefectiveSelectors.withoutDuplicatesFilter(index, query);

        assertEquals(2, Fixtures.ids(defective).stream().filter(id -> id == 1).count());
        assertMessage("I2", defective, index, query);
    }

    @Test
    void splitCounterexampleIsDetectedAsI1() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 2);
        int itemId = 1;
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);

        assertFalse(index.partitionHolds());
        assertMessage("I1", List.of(index.getItem(itemId)), index, query);
    }

    @Test
    void splitIndexTraceRecordsDuplicateDrop() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 3);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        PipelineTrace trace = new PipelineTrace(null);

        assertThrows(IllegalStateException.class,
                () -> new CandidateSelector(index).select(query, trace));
        assertTrue(trace.getEvents().contains("drop i1 duplicate"),
                trace.getEvents().toString());
    }

    @Test
    void selectorRejectsSplitIndex() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 3);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new CandidateSelector(index).select(query));
        assertTrue(error.getMessage().startsWith("I1:"));
    }

    @Test
    void selectorRejectsDroppedItem() {
        Index index = Fixtures.index12();
        BrokenIndexes.drop(index, 12);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);

        assertFalse(index.partitionHolds());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new CandidateSelector(index).select(query));
        assertTrue(error.getMessage().startsWith("I1:"));
    }

    @Test
    void selectorRejectsMislabeledItem() {
        Index index = Fixtures.index12();
        BrokenIndexes.moveLabel(index, 1, 2);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);

        assertFalse(index.partitionHolds());
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new CandidateSelector(index).select(query));
        assertTrue(error.getMessage().startsWith("I1:"));
    }

    private static void assertMessage(String property, List<Item> result, Index index,
                                      ColdStartQuery query) {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> Invariants.check(result, index, query));
        assertTrue(error.getMessage().startsWith(property + ":"), error.getMessage());
    }
}
