package ru.tulareu.fmspo.candidates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class Lab4ExperimentTest {

    @Test
    void runsAllScenariosAndDetectorCheck() {
        List<String> lines = new ArrayList<>();
        new Lab4Experiment(lines::add).run();

        assertTrue(lines.contains("=== Scenario N (normal) ==="));
        assertTrue(lines.contains("=== Scenario B (boundary) ==="));
        assertTrue(lines.contains("=== Scenario V (quota/blocked) ==="));
        assertTrue(lines.contains("  result: [1, 6, 12]"));
        assertTrue(lines.contains("  result: [7]"));
        assertTrue(lines.contains("  result: [1, 12]"));
        assertTrue(lines.stream().anyMatch(line -> line.contains("S2: detected")));
        assertTrue(lines.stream().anyMatch(line -> line.contains("S1: detected")));
        assertTrue(lines.stream().anyMatch(line -> line.contains("I2: detected")));
        assertEquals("All scenarios finished, Invariants.check passed.", lines.get(lines.size() - 1));
    }
}
