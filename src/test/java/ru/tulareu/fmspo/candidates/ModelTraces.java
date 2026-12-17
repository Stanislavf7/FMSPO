package ru.tulareu.fmspo.candidates;

import java.util.List;
import java.util.Set;

final class ModelTraces {

    record Trace(String id, String title, int nprobe, int budget, int quota,
                 Set<Integer> blocked, List<String> events, List<Integer> result) {
    }

    private ModelTraces() {
    }

    static Trace normal() {
        return new Trace("N", "Нормальный сценарий", 2, 4, 2, Set.of(7, 11),
                List.of(
                        "probe r3 d=0",
                        "probe r1 d=2",
                        "candidate i7",
                        "candidate i12",
                        "candidate i1",
                        "candidate i6",
                        "drop i7 blocked",
                        "select i1",
                        "select i6",
                        "select i12"),
                List.of(1, 6, 12));
    }

    static Trace boundary() {
        return new Trace("B", "Граничный сценарий", 1, 1, 1, Set.of(),
                List.of(
                        "probe r3 d=0",
                        "candidate i7",
                        "candidate i12",
                        "select i7",
                        "drop i12 budget"),
                List.of(7));
    }

    static Trace quota() {
        return new Trace("V", "Проверка квоты и запрета", 2, 4, 1, Set.of(7),
                List.of(
                        "probe r3 d=0",
                        "probe r1 d=2",
                        "candidate i7",
                        "candidate i12",
                        "candidate i1",
                        "candidate i6",
                        "drop i7 blocked",
                        "select i1",
                        "drop i6 quota r1",
                        "select i12"),
                List.of(1, 12));
    }

    static List<Trace> all() {
        return List.of(normal(), boundary(), quota());
    }
}
