package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class CandidateProperties {

    record Scenario(List<Item> catalog, List<int[]> centers, int[] queryFeatures,
                    int nprobe, int budget, int quota, Set<Integer> blocked) {

        Index index() {
            return new Index(catalog, centers);
        }

        ColdStartQuery query() {
            return new ColdStartQuery(queryFeatures, nprobe, budget, quota, blocked);
        }
    }

    @Provide
    Arbitrary<Scenario> scenarios() {
        return Arbitraries.integers().between(1, 12).flatMap(size -> Combinators.combine(
                Arbitraries.integers().between(-5, 5).list().ofSize(size * 2),
                Arbitraries.integers().between(1, 4).flatMap(regions ->
                        Arbitraries.integers().between(-5, 5).list().ofSize(regions * 2)
                                .map(flat -> centers(flat))),
                Arbitraries.integers().between(-5, 5).list().ofSize(2),
                Arbitraries.integers().between(0, 5),
                Arbitraries.integers().between(0, size),
                Arbitraries.integers().between(0, size),
                Arbitraries.integers().between(1, size).set().ofMaxSize(size)
        ).as((features, centers, queryFeatures, nprobe, budget, quota, blocked) ->
                new Scenario(catalog(features, size), centers,
                        toArray(queryFeatures), nprobe, budget, quota, blocked)));
    }

    @Property(tries = 300)
    void outputSatisfiesRequirements(@ForAll("scenarios") Scenario scenario) {
        Index index = scenario.index();
        ColdStartQuery query = scenario.query();
        List<Item> result = new CandidateSelector(index).select(query);
        List<Integer> ids = Fixtures.ids(result);

        assertEquals(ids.size(), new HashSet<>(ids).size(), "R2: duplicates in result");
        assertTrue(ids.stream().allMatch(id -> index.getItem(id) != null), "R2: unknown catalog item");
        assertTrue(ids.stream().allMatch(query::isAllowed), "R3: blocked item in result");
        assertTrue(result.size() <= query.getBudget(), "R3: budget exceeded");

        for (Index.Region region : index.getRegions()) {
            long count = ids.stream()
                    .filter(id -> index.getRegionOf(id) == region.getRegionId())
                    .count();
            assertTrue(count <= query.getQuotaPerRegion(), "R4:   ");
        }

        int[] previous = {Integer.MIN_VALUE};
        for (Item item : result) {
            int distance = item.distanceTo(query.getFeatures());
            assertTrue(distance >= previous[0], "result is not ordered by distance");
            previous[0] = distance;
        }
    }

    @Property(tries = 300)
    void partitionHoldsForConstructedIndex(@ForAll("scenarios") Scenario scenario) {
        assertTrue(scenario.index().partitionHolds(), "R1: partition broken");
    }

    @Property(tries = 300)
    void resultMatchesIndependentReference(@ForAll("scenarios") Scenario scenario) {
        List<Integer> actual = Fixtures.ids(new CandidateSelector(scenario.index())
                .select(scenario.query()));
        List<Integer> expected = ReferenceSelector.select(scenario.catalog(),
                scenario.centers(), scenario.query());
        assertEquals(expected, actual, "mismatch with reference implementation");
    }

    @Property(tries = 300)
    void repeatedRunsAreDeterministic(@ForAll("scenarios") Scenario scenario) {
        CandidateSelector selector = new CandidateSelector(scenario.index());
        assertEquals(Fixtures.ids(selector.select(scenario.query())),
                Fixtures.ids(selector.select(scenario.query())));
    }

    @Property(tries = 300)
    void emptyResultOnlyWhenNoCandidateIsFeasible(@ForAll("scenarios") Scenario scenario) {
        Index index = scenario.index();
        ColdStartQuery query = scenario.query();
        List<Item> result = new CandidateSelector(index).select(query);
        if (result.isEmpty()) {
            boolean anyAllowed = index.probe(query.getFeatures(), query.getNprobe()).stream()
                    .flatMap(region -> region.getItemIds().stream())
                    .anyMatch(query::isAllowed);
            assertFalse(anyAllowed && query.getBudget() > 0 && query.getQuotaPerRegion() > 0,
                    "L1: empty result despite feasible candidate");
        }
    }

    private static List<Item> catalog(List<Integer> features, int size) {
        List<Item> catalog = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            catalog.add(new Item(i, new int[] {
                    features.get((i - 1) * 2), features.get((i - 1) * 2 + 1)}));
        }
        return catalog;
    }

    private static List<int[]> centers(List<Integer> flat) {
        List<int[]> centers = new ArrayList<>();
        for (int i = 0; i < flat.size(); i += 2) {
            centers.add(new int[] {flat.get(i), flat.get(i + 1)});
        }
        return centers;
    }

    private static int[] toArray(List<Integer> values) {
        return new int[] {values.get(0), values.get(1)};
    }
}
