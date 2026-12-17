package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CandidateSelectorTest {

    @Test
    void normalScenarioSelectsAllowedItemsWithinLimits() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        PipelineTrace trace = new PipelineTrace(null);

        List<Item> result = new CandidateSelector(index).select(query, trace);

        assertEquals(List.of(1, 6, 12), Fixtures.ids(result));
        assertEquals(2, trace.getProbedRegions());
        assertEquals(4, trace.getCollected());
        assertEquals(1, trace.getBlockedDropped());
        assertEquals(0, trace.getDuplicatesDropped());
        assertEquals(0, trace.getQuotaRejected());
        assertEquals(0, trace.getBudgetCut());
        assertEquals(3, trace.getSelected());
    }

    @Test
    void boundaryScenarioStopsAtBudget() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(1, 1, 1);
        PipelineTrace trace = new PipelineTrace(null);

        List<Item> result = new CandidateSelector(index).select(query, trace);

        assertEquals(List.of(7), Fixtures.ids(result));
        assertEquals(1, trace.getBudgetCut());
        assertEquals(1, trace.getSelected());
    }

    @Test
    void quotaScenarioRejectsSecondItemOfRegion() {
        Index index = Fixtures.index12();
        ColdStartQuery query = Fixtures.query(2, 4, 1, 7);
        PipelineTrace trace = new PipelineTrace(null);

        List<Item> result = new CandidateSelector(index).select(query, trace);

        assertEquals(List.of(1, 12), Fixtures.ids(result));
        assertEquals(1, trace.getQuotaRejected());
        assertEquals(1, trace.getBlockedDropped());
    }

    @Test
    void zeroBudgetProducesEmptyResult() {
        List<Item> result = new CandidateSelector(Fixtures.index12())
                .select(Fixtures.query(2, 0, 2));
        assertTrue(result.isEmpty());
    }

    @Test
    void zeroQuotaProducesEmptyResult() {
        List<Item> result = new CandidateSelector(Fixtures.index12())
                .select(Fixtures.query(2, 4, 0));
        assertTrue(result.isEmpty());
    }

    @Test
    void allBlockedProducesEmptyResult() {
        List<Item> result = new CandidateSelector(Fixtures.index12())
                .select(Fixtures.query(2, 4, 2, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12));
        assertTrue(result.isEmpty());
    }

    @Test
    void zeroProbeProducesEmptyResult() {
        List<Item> result = new CandidateSelector(Fixtures.index12())
                .select(Fixtures.query(0, 4, 2));
        assertTrue(result.isEmpty());
    }

    @Test
    void blockedItemsNeverAppear() {
        ColdStartQuery query = Fixtures.query(2, 4, 2, 1, 7, 11);
        List<Item> result = new CandidateSelector(Fixtures.index12()).select(query);
        assertEquals(List.of(6, 12), Fixtures.ids(result));
        assertFalse(result.stream().anyMatch(item -> !query.isAllowed(item.getId())));
    }

    @Test
    void resultIsOrderedByDistance() {
        List<Item> result = new CandidateSelector(Fixtures.index12())
                .select(Fixtures.query(3, 12, 12));
        int[] previous = {-1};
        for (Item item : result) {
            int distance = item.distanceTo(new int[] {1, 1});
            assertTrue(distance >= previous[0]);
            previous[0] = distance;
        }
    }

    @Test
    void repeatedRunsAreDeterministic() {
        CandidateSelector selector = new CandidateSelector(Fixtures.index12());
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        assertEquals(Fixtures.ids(selector.select(query)), Fixtures.ids(selector.select(query)));
    }

    @Test
    void traceDoesNotChangeResult() {
        CandidateSelector selector = new CandidateSelector(Fixtures.index12());
        ColdStartQuery query = Fixtures.query(2, 4, 2, 7, 11);
        assertEquals(Fixtures.ids(selector.select(query)),
                Fixtures.ids(selector.select(query, new PipelineTrace(null))));
    }
}
