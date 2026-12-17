package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Collects selection events/counters; does not affect the selection result. */
public class PipelineTrace {

    private final Consumer<String> log;
    private final List<String> events = new ArrayList<>();
    private int probedRegions;
    private int collected;
    private int blockedDropped;
    private int duplicatesDropped;
    private int quotaRejected;
    private int budgetCut;
    private int selected;

    public PipelineTrace(Consumer<String> log) {
        this.log = log;
    }

    public void probed(int regionId, int distance) {
        probedRegions++;
        record("probe r" + regionId + " d=" + distance);
    }

    public void collected(int itemId) {
        collected++;
        record("candidate i" + itemId);
    }

    public void blockedDropped(int itemId) {
        blockedDropped++;
        record("drop i" + itemId + " blocked");
    }

    public void duplicatesDropped(int itemId) {
        duplicatesDropped++;
        record("drop i" + itemId + " duplicate");
    }

    public void quotaRejected(int itemId, int regionId) {
        quotaRejected++;
        record("drop i" + itemId + " quota r" + regionId);
    }

    public void budgetCut(int itemId) {
        budgetCut++;
        record("drop i" + itemId + " budget");
    }

    public void selected(int itemId) {
        selected++;
        record("select i" + itemId);
    }

    private void record(String event) {
        events.add(event);
        if (log != null) {
            log.accept("    " + event);
        }
    }

    public List<String> getEvents() {
        return List.copyOf(events);
    }

    public int getProbedRegions() { return probedRegions; }
    public int getCollected() { return collected; }
    public int getBlockedDropped() { return blockedDropped; }
    public int getDuplicatesDropped() { return duplicatesDropped; }
    public int getQuotaRejected() { return quotaRejected; }
    public int getBudgetCut() { return budgetCut; }
    public int getSelected() { return selected; }
}
