package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Runs N/B/V scenarios with trace and runtime invariant checks. */
public class Lab4Experiment {

    private static final int CATALOG_SIZE = 12;
    private final Consumer<String> out;

    public Lab4Experiment(Consumer<String> out) {
        this.out = out;
    }

    public static void main(String[] args) {
        new Lab4Experiment(System.out::println).run();
    }

    public void run() {
        Index index = new Index(catalog(), Arrays.asList(
                new int[] {0, 0},
                new int[] {3, 1},
                new int[] {1, 1}));

        out.accept("Catalog: " + index.getCatalogSize() + " items, regions: " + index.getRegions().size());
        for (Index.Region region : index.getRegions()) {
            out.accept("  r" + region.getRegionId() + " -> " + region.getItemIds());
        }

        scenario(index, "N (normal)", 2, 4, 2, new HashSet<>(Arrays.asList(7, 11)));
        scenario(index, "B (boundary)", 1, 1, 1, new HashSet<>());
        scenario(index, "V (quota/blocked)", 2, 4, 1, new HashSet<>(Arrays.asList(7)));
        detectorCheck(index);

        out.accept("");
        out.accept("All scenarios finished, Invariants.check passed.");
    }

    private void scenario(Index index, String name, int nprobe, int budget,
                          int quota, Set<Integer> blocked) {
        out.accept("");
        out.accept("=== Scenario " + name + " ===");
        out.accept("  params: nprobe=" + nprobe + ", budget=" + budget
                + ", quota=" + quota + ", blocked=" + blocked);

        ColdStartQuery query = new ColdStartQuery(new int[] {1, 1}, nprobe, budget, quota, blocked);
        PipelineTrace trace = new PipelineTrace(out);
        List<Item> result = new CandidateSelector(index).select(query, trace);

        out.accept("  result: " + ids(result));
        out.accept("  counters: probe=" + trace.getProbedRegions()
                + ", collected=" + trace.getCollected()
                + ", blocked=" + trace.getBlockedDropped()
                + ", duplicate=" + trace.getDuplicatesDropped()
                + ", quota=" + trace.getQuotaRejected()
                + ", budget=" + trace.getBudgetCut()
                + ", selected=" + trace.getSelected());
        out.accept("  properties: I1-I4,S1-S2 ok, " + liveness(query, result, trace));
    }

    private void detectorCheck(Index index) {
        out.accept("");
        out.accept("=== Detector check (expected violations) ===");
        ColdStartQuery strict = new ColdStartQuery(new int[] {1, 1}, 2, 4, 1,
                new HashSet<>(Arrays.asList(7)));
        expectViolation("S2", Arrays.asList(index.getItem(1), index.getItem(6)), index, strict);
        expectViolation("S1", Arrays.asList(index.getItem(7)), index, strict);

        ColdStartQuery loose = new ColdStartQuery(new int[] {1, 1}, 2, 4, 4, new HashSet<>());
        expectViolation("I2", Arrays.asList(index.getItem(1), index.getItem(1)), index, loose);
    }

    private void expectViolation(String expected, List<Item> wrong, Index index, ColdStartQuery query) {
        try {
            Invariants.check(wrong, index, query);
            out.accept("  " + expected + ": NOT detected (detector error)");
        } catch (IllegalStateException e) {
            out.accept("  " + expected + ": detected -> " + e.getMessage());
        }
    }

    private String liveness(ColdStartQuery query, List<Item> result, PipelineTrace trace) {
        int candidates = trace.getCollected() - trace.getBlockedDropped() - trace.getDuplicatesDropped();
        boolean feasible = query.getBudget() > 0 && query.getQuotaPerRegion() > 0 && candidates > 0;
        if (feasible && result.isEmpty()) {
            throw new IllegalStateException("L1: empty result despite feasible conditions");
        }
        return (feasible ? "L1 ok" : "L1 n/a") + ", L2 ok";
    }

    private static String ids(List<Item> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i).getId());
        }
        return sb.append(']').toString();
    }

    private static List<Item> catalog() {
        List<Item> catalog = new ArrayList<>();
        for (int i = 1; i <= CATALOG_SIZE; i++) {
            catalog.add(new Item(i, new int[] {i % 6, i / 6}));
        }
        return catalog;
    }
}
