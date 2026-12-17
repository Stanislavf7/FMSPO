package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/** Small reproducible demo run. */
public class Demo {

    public static void main(String[] args) {
        List<Item> catalog = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            catalog.add(new Item(i, new int[] {i % 6, i / 6}));
        }

        List<int[]> centers = Arrays.asList(
                new int[] {0, 0},
                new int[] {3, 1},
                new int[] {1, 1}
        );

        Index index = new Index(catalog, centers);

        System.out.println("catalog size = " + index.getCatalogSize());
        System.out.println("regions = " + index.getRegions().size());
        for (Index.Region region : index.getRegions()) {
            System.out.println("  region " + region.getRegionId() + " -> " + region.getItemIds());
        }

        ColdStartQuery query = new ColdStartQuery(
                new int[] {1, 1},
                2,
                4,
                2,
                new HashSet<>(Arrays.asList(7, 11)));

        List<Item> result = new CandidateSelector(index).select(query);
        System.out.println("selection size = " + result.size());
        for (Item item : result) {
            System.out.println("  id=" + item.getId()
                    + " region=" + index.getRegionOf(item.getId())
                    + " distance=" + item.distanceTo(query.getFeatures()));
        }
    }
}
