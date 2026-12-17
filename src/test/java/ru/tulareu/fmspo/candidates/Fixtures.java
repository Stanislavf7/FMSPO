package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

final class Fixtures {

    static final List<int[]> CENTERS = List.of(
            new int[] {0, 0},
            new int[] {3, 1},
            new int[] {1, 1});

    private Fixtures() {
    }

    static List<Item> catalog12() {
        List<Item> catalog = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            catalog.add(new Item(i, new int[] {i % 6, i / 6}));
        }
        return catalog;
    }

    static Index index12() {
        return new Index(catalog12(), CENTERS);
    }

    static ColdStartQuery query(int nprobe, int budget, int quota, Integer... blocked) {
        return new ColdStartQuery(new int[] {1, 1}, nprobe, budget, quota,
                new HashSet<>(Arrays.asList(blocked)));
    }

    static List<Integer> ids(List<Item> items) {
        return items.stream().map(Item::getId).toList();
    }
}
