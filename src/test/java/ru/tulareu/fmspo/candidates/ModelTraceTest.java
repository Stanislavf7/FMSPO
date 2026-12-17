package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ModelTraceTest {

    static Stream<ModelTraces.Trace> traces() {
        return ModelTraces.all().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("traces")
    void implementationReproducesModelTrace(ModelTraces.Trace expected) {
        Index index = Fixtures.index12();
        ColdStartQuery query = new ColdStartQuery(new int[] {1, 1},
                expected.nprobe(), expected.budget(), expected.quota(), expected.blocked());
        PipelineTrace trace = new PipelineTrace(null);

        List<Item> result = new CandidateSelector(index).select(query, trace);

        assertEquals(expected.events(), trace.getEvents());
        assertEquals(expected.result(), Fixtures.ids(result));
        assertTrue(index.partitionHolds());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("traces")
    void mappingOfAbstractStateIsConsistent(ModelTraces.Trace expected) {
        Index index = Fixtures.index12();
        assertEquals(1, index.getRegionOf(1));
        assertEquals(1, index.getRegionOf(6));
        assertEquals(2, index.getRegionOf(2));
        assertEquals(2, index.getRegionOf(3));
        assertEquals(2, index.getRegionOf(4));
        assertEquals(2, index.getRegionOf(5));
        assertEquals(2, index.getRegionOf(8));
        assertEquals(2, index.getRegionOf(9));
        assertEquals(2, index.getRegionOf(10));
        assertEquals(2, index.getRegionOf(11));
        assertEquals(3, index.getRegionOf(7));
        assertEquals(3, index.getRegionOf(12));
        assertEquals(3, index.getRegions().size());
    }
}
