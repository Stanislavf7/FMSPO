package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CandidateSelectorParameterizedTest {

    record Case(String id, String requirement, int nprobe, int budget, int quota,
                Set<Integer> blocked, List<Integer> expected) {
        @Override
        public String toString() {
            return id + " (" + requirement + ")";
        }
    }

    static Stream<Case> cases() {
        return Stream.of(
                new Case("T1", "R2-R4", 2, 4, 2, Set.of(7, 11), List.of(1, 6, 12)),
                new Case("T2", "R3", 1, 1, 1, Set.of(), List.of(7)),
                new Case("T3", "R4", 2, 4, 1, Set.of(7), List.of(1, 12)),
                new Case("T4", "R3", 2, 0, 2, Set.of(), List.of()),
                new Case("T5", "R4", 2, 4, 0, Set.of(), List.of()),
                new Case("T6", "R3", 2, 4, 2,
                        Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12), List.of()),
                new Case("T7", "R1", 0, 4, 2, Set.of(), List.of()),
                new Case("T8", "R3", 3, 6, 6, Set.of(), List.of(7, 1, 6, 8, 12, 2)),
                new Case("T9", "R2", 3, 12, 12, Set.of(),
                        List.of(7, 1, 6, 8, 12, 2, 9, 3, 10, 4, 11, 5)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void matchesExpectedResult(Case testCase) {
        ColdStartQuery query = new ColdStartQuery(new int[] {1, 1}, testCase.nprobe(),
                testCase.budget(), testCase.quota(), testCase.blocked());
        List<Item> result = new CandidateSelector(Fixtures.index12()).select(query);

        assertEquals(testCase.expected(), Fixtures.ids(result));
        assertEquals(result.size(), Fixtures.ids(result).stream().distinct().count());
        assertTrue(result.size() <= testCase.budget());
        assertTrue(result.stream().allMatch(item -> query.isAllowed(item.getId())));
    }
}
