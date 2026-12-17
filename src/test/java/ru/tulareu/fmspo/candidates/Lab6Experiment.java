package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Runs randomized differential checks on correct and intentionally broken index states. */
public final class Lab6Experiment {

    private static final int[] SIZES = {12, 24, 48};
    private static final int REGION_COUNT = 3;
    private static final int STATES_PER_SIZE = 20;
    private static final int REPEATS = 3;
    private static final long SEED = 20261112L;
    private static final int NPROBE = 2;
    private static final int BUDGET = 4;
    private static final int QUOTA = 1;

    private static final List<String> TYPES = List.of(
            "correct", "split", "drop", "mislabel", "ghost_probed", "ghost_unprobed");

    private int unstable;

    public static void main(String[] args) {
        new Lab6Experiment().run();
    }

    public void run() {
        System.out.println("Lab 6 experiment: sequential checks on random states");
        System.out.println("Sizes=" + Arrays.toString(SIZES) + ", regions=" + REGION_COUNT
                + ", states/size=" + STATES_PER_SIZE + ", repeats=" + REPEATS + ", seed=" + SEED);
        System.out.println("nprobe=" + NPROBE + ", budget=" + BUDGET + ", quota=" + QUOTA);
        System.out.println();

        Random random = new Random(SEED);
        Map<String, Counts> checked = emptyCounts();
        Map<String, Counts> unchecked = emptyCounts();
        Map<String, String> examples = new LinkedHashMap<>();
        int states = 0;
        int skipped = 0;

        for (int size : SIZES) {
            for (int number = 0; number < STATES_PER_SIZE; number++) {
                State state = randomState(size, "s" + size + "-" + number, random);
                if (state == null) {
                    skipped++;
                    continue;
                }
                states++;

                Result baseChecked = repeat(state, "correct", 0, true);
                Result baseUnchecked = repeat(state, "correct", 0, false);
                checked.get("correct").add(baseChecked);
                unchecked.get("correct").add(baseUnchecked);
                examples.putIfAbsent("correct", describe(state, baseChecked));

                for (String type : TYPES.subList(1, TYPES.size())) {
                    Result withCheck = repeat(state, type, states, true);
                    Result withoutCheck = repeat(state, type, states, false);
                    checked.get(type).add(withCheck);
                    unchecked.get(type).add(withoutCheck);
                    examples.putIfAbsent(type, describe(state, withCheck));
                }
            }
        }

        System.out.println("States: " + states + ", skipped: " + skipped);
        System.out.println("Legend: OK=satisfies R2-R4, SILENT=bad result not detected, I1=partition check, OTHER=other exception, CRASH=runtime error");
        System.out.println();
        printCounts("Table 1 - correct partition", checked.get("correct"));
        System.out.println();
        printTable("Table 2 - broken partitions, I1 check enabled", checked);
        System.out.println();
        printTable("Table 3 - broken partitions, I1 check disabled", unchecked);
        System.out.println();
        System.out.println("Examples:");
        for (String type : TYPES) {
            System.out.println("  " + type + ": " + examples.getOrDefault(type, "n/a"));
        }

        long silentTotal = TYPES.subList(1, TYPES.size()).stream().mapToLong(type -> checked.get(type).silent).sum();
        long uncheckedSilentTotal = TYPES.subList(1, TYPES.size()).stream().mapToLong(type -> unchecked.get(type).silent).sum();
        long uncheckedCrashTotal = TYPES.subList(1, TYPES.size()).stream().mapToLong(type -> unchecked.get(type).crash).sum();
        System.out.println();
        System.out.println("Summary: silent(with check)=" + silentTotal
                + ", silent(no I1 check)=" + uncheckedSilentTotal
                + ", crashes(no I1 check)=" + uncheckedCrashTotal
                + ", unstable runs=" + unstable + ".");
    }

    private Result repeat(State state, String type, int serial, boolean withCheck) {
        Result first = null;
        for (int attempt = 0; attempt < REPEATS; attempt++) {
            Index index = state.index();
            if (!"correct".equals(type)) {
                corrupt(type, index, state.query(), serial);
            }
            Result current = withCheck ? runChecked(index, state.query()) : runUnchecked(index, state.query());
            if (first == null) {
                first = current;
            } else if (!first.equals(current)) {
                unstable++;
            }
        }
        return first;
    }

    private Result runChecked(Index index, ColdStartQuery query) {
        try {
            return classify(new CandidateSelector(index).select(query), index, query);
        } catch (IllegalStateException e) {
            return propertyFailure(e);
        } catch (RuntimeException e) {
            return new Result(Outcome.CRASH, e.getClass().getSimpleName());
        }
    }

    private Result runUnchecked(Index index, ColdStartQuery query) {
        try {
            return classify(DefectiveSelectors.withoutFinalCheck(index, query), index, query);
        } catch (IllegalStateException e) {
            return propertyFailure(e);
        } catch (RuntimeException e) {
            return new Result(Outcome.CRASH, e.getClass().getSimpleName());
        }
    }

    private Result propertyFailure(IllegalStateException error) {
        String message = error.getMessage() == null ? "" : error.getMessage();
        if (message.startsWith("I1:")) {
            return new Result(Outcome.I1, message);
        }
        return new Result(Outcome.OTHER, message);
    }

    private Result classify(List<Item> result, Index index, ColdStartQuery query) {
        List<Integer> ids = Fixtures.ids(result);
        if (new HashSet<>(ids).size() != ids.size()) {
            return new Result(Outcome.SILENT, "R2: duplicate");
        }
        for (int id : ids) {
            if (index.getItem(id) == null) {
                return new Result(Outcome.SILENT, "R2: unknown item");
            }
            if (!query.isAllowed(id)) {
                return new Result(Outcome.SILENT, "R3: blocked item");
            }
        }
        if (ids.size() > query.getBudget()) {
            return new Result(Outcome.SILENT, "R3: budget exceeded");
        }
        Map<Integer, Integer> perRegion = new HashMap<>();
        for (int id : ids) {
            for (Index.Region region : index.getRegions()) {
                if (region.getItemIds().contains(id)) {
                    perRegion.merge(region.getRegionId(), 1, Integer::sum);
                }
            }
        }
        for (Map.Entry<Integer, Integer> entry : perRegion.entrySet()) {
            if (entry.getValue() > query.getQuotaPerRegion()) {
                return new Result(Outcome.SILENT, "R4: quota r" + entry.getKey());
            }
        }
        return new Result(Outcome.OK, "");
    }

    private void corrupt(String type, Index index, ColdStartQuery query, int serial) {
        List<Index.Region> probed = index.probe(query.getFeatures(), query.getNprobe());
        int first = probed.get(0).getRegionId();
        int second = probed.get(1).getRegionId();
        int third = 6 - first - second;
        switch (type) {
            case "split" -> BrokenIndexes.split(index, firstItem(probed.get(0)), second);
            case "drop" -> BrokenIndexes.drop(index, lastItem(probed.get(1)));
            case "mislabel" -> BrokenIndexes.moveLabel(index, firstItem(probed.get(0)), second);
            case "ghost_probed" -> BrokenIndexes.addGhost(index, first, 10_000 + serial);
            case "ghost_unprobed" -> BrokenIndexes.addGhost(index, third, 10_000 + serial);
            default -> throw new IllegalArgumentException(type);
        }
    }

    private State randomState(int size, String id, Random random) {
        for (int attempt = 0; attempt < 100; attempt++) {
            List<Item> catalog = new ArrayList<>();
            for (int itemId = 1; itemId <= size; itemId++) {
                catalog.add(new Item(itemId, new int[] {random.nextInt(9) - 4, random.nextInt(9) - 4}));
            }
            List<int[]> centers = new ArrayList<>();
            while (centers.size() < REGION_COUNT) {
                int[] candidate = {random.nextInt(7) - 3, random.nextInt(7) - 3};
                boolean duplicate = centers.stream().anyMatch(center -> center[0] == candidate[0] && center[1] == candidate[1]);
                if (!duplicate) {
                    centers.add(candidate);
                }
            }
            int[] queryFeatures = {random.nextInt(9) - 4, random.nextInt(9) - 4};
            ColdStartQuery query = new ColdStartQuery(queryFeatures, NPROBE, BUDGET, QUOTA, Set.of());
            Index index = new Index(catalog, centers);
            boolean emptyRegion = index.getRegions().stream().anyMatch(region -> region.getItemIds().isEmpty());
            if (!emptyRegion) {
                return new State(id, catalog, centers, query);
            }
        }
        return null;
    }

    private static int firstItem(Index.Region region) { return region.getItemIds().get(0); }
    private static int lastItem(Index.Region region) {
        List<Integer> ids = region.getItemIds();
        return ids.get(ids.size() - 1);
    }

    private static Map<String, Counts> emptyCounts() {
        Map<String, Counts> counts = new LinkedHashMap<>();
        for (String type : TYPES) counts.put(type, new Counts());
        return counts;
    }

    private static void printCounts(String title, Counts counts) {
        System.out.println(title);
        System.out.println("type               total    OK SILENT   I1 OTHER CRASH");
        System.out.println(counts.row("correct"));
    }

    private static void printTable(String title, Map<String, Counts> counts) {
        System.out.println(title);
        System.out.println("type               total    OK SILENT   I1 OTHER CRASH");
        for (String type : TYPES.subList(1, TYPES.size())) {
            System.out.println(counts.get(type).row(type));
        }
    }

    private static String describe(State state, Result result) {
        return state.id() + " -> " + result.outcome() + (result.detail().isEmpty() ? "" : " (" + result.detail() + ")");
    }

    private enum Outcome { OK, SILENT, I1, OTHER, CRASH }
    private record Result(Outcome outcome, String detail) { }
    private record State(String id, List<Item> catalog, List<int[]> centers, ColdStartQuery query) {
        Index index() { return new Index(catalog, centers); }
    }

    private static final class Counts {
        private int ok;
        private int silent;
        private int i1;
        private int other;
        private int crash;

        void add(Result result) {
            switch (result.outcome()) {
                case OK -> ok++;
                case SILENT -> silent++;
                case I1 -> i1++;
                case OTHER -> other++;
                case CRASH -> crash++;
            }
        }

        String row(String label) {
            return String.format("%-18s %5d %5d %5d %5d %5d %5d",
                    label, ok + silent + i1 + other + crash, ok, silent, i1, other, crash);
        }
    }
}
