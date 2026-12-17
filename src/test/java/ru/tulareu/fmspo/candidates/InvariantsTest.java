package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InvariantsTest {

    @Test
    void correctResultPasses() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        List<Item> result = new CandidateSelector(index).select(query);
        assertDoesNotThrow(() -> Invariants.check(result, index, query));
    }

    @Test
    void duplicateIsReportedAsI2() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        List<Item> result = new ArrayList<>(new CandidateSelector(index).select(query));
        result.add(result.get(0));
        assertMessage("I2", result, index, query);
    }

    @Test
    void blockedItemIsReportedAsS1() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        assertMessage("S1", List.of(index.getItem(7)), index, query);
    }

    @Test
    void budgetOverflowIsReportedAsI4() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2);
        List<Item> result = new CandidateSelector(index).select(Fixtures.query(3, 12, 12));
        assertMessage("I4", result, index, query);
    }

    @Test
    void quotaOverflowIsReportedAsS2() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7);
        assertMessage("S2", List.of(index.getItem(1), index.getItem(6)), index, query);
    }

    @Test
    void missingCatalogItemIsReportedAsI3() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        Item ghost = new Item(999, new int[] {0, 0});
        assertMessage("I3", List.of(ghost), index, query);
    }

    @Test
    void brokenPartitionIsReportedAsI1() {
        Index index = Fixtures.index12();
        BrokenIndexes.split(index, 1, 2);
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        List<Item> result = List.of(index.getItem(1));
        assertMessage("I1", result, index, query);
    }

    private static void assertMessage(String property, List<Item> result, Index index,
                                      ColdStartQuery query) {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> Invariants.check(result, index, query));
        assertTrue(error.getMessage().startsWith(property + ":"), error.getMessage());
    }
}
