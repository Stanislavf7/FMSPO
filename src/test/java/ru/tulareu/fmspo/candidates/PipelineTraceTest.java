package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PipelineTraceTest {

    @Test
    void recordsEventsAndCounters() {
        List<String> log = new ArrayList<>();
        PipelineTrace trace = new PipelineTrace(log::add);

        trace.probed(1, 0);
        trace.collected(1);
        trace.blockedDropped(1);
        trace.duplicatesDropped(1);
        trace.quotaRejected(1, 1);
        trace.budgetCut(1);
        trace.selected(1);

        assertEquals(List.of(
                "    probe r1 d=0",
                "    candidate i1",
                "    drop i1 blocked",
                "    drop i1 duplicate",
                "    drop i1 quota r1",
                "    drop i1 budget",
                "    select i1"), log);
        assertEquals(List.of(
                "probe r1 d=0",
                "candidate i1",
                "drop i1 blocked",
                "drop i1 duplicate",
                "drop i1 quota r1",
                "drop i1 budget",
                "select i1"), trace.getEvents());
        assertEquals(1, trace.getProbedRegions());
        assertEquals(1, trace.getCollected());
        assertEquals(1, trace.getBlockedDropped());
        assertEquals(1, trace.getDuplicatesDropped());
        assertEquals(1, trace.getQuotaRejected());
        assertEquals(1, trace.getBudgetCut());
        assertEquals(1, trace.getSelected());
    }

    @Test
    void worksWithoutLogConsumer() {
        PipelineTrace trace = new PipelineTrace(null);
        trace.probed(2, 5);
        trace.selected(3);
        assertEquals(List.of("probe r2 d=5", "select i3"), trace.getEvents());
    }
}
