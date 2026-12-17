package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Index {

    public static class Region {
        private final int regionId;
        private final int[] center;
        private final List<Integer> itemIds = new ArrayList<>();

        Region(int regionId, int[] center) {
            this.regionId = regionId;
            this.center = center.clone();
        }

        public int getRegionId() {
            return regionId;
        }

        public int[] getCenter() {
            return center.clone();
        }

        public List<Integer> getItemIds() {
            return List.copyOf(itemIds);
        }

        public int distanceTo(int[] query) {
            int sum = 0;
            for (int i = 0; i < center.length; i++) {
                int d = center[i] - query[i];
                sum += d * d;
            }
            return sum;
        }
    }

    private final Map<Integer, Item> catalog = new LinkedHashMap<>();
    private final List<Region> regions = new ArrayList<>();
    private final Map<Integer, Integer> itemRegion = new LinkedHashMap<>();

    public Index(List<Item> items, List<int[]> centers) {
        for (int i = 0; i < centers.size(); i++) {
            regions.add(new Region(i + 1, centers.get(i)));
        }
        for (Item item : items) {
            catalog.put(item.getId(), item);

            int bestRegion = 1;
            int bestDistance = Integer.MAX_VALUE;
            for (Region region : regions) {
                int d = region.distanceTo(item.getFeatures());
                if (d < bestDistance) {
                    bestDistance = d;
                    bestRegion = region.getRegionId();
                }
            }
            itemRegion.put(item.getId(), bestRegion);
            regions.get(bestRegion - 1).itemIds.add(item.getId());
        }
    }

    public Item getItem(int id) {
        return catalog.get(id);
    }

    public List<Region> getRegions() {
        return List.copyOf(regions);
    }

    public int getRegionOf(int itemId) {
        return itemRegion.get(itemId);
    }

    public int getCatalogSize() {
        return catalog.size();
    }

    /** I1: each catalog item belongs to exactly one region and labels are consistent. */
    public boolean partitionHolds() {
        Set<Integer> seen = new HashSet<>();
        for (Region region : regions) {
            for (Integer itemId : region.itemIds) {
                if (!catalog.containsKey(itemId)) {
                    return false;
                }
                if (!Integer.valueOf(region.regionId).equals(itemRegion.get(itemId))) {
                    return false;
                }
                if (!seen.add(itemId)) {
                    return false;
                }
            }
        }
        return seen.size() == catalog.size();
    }

    /** Returns up to nprobe regions closest to the query. */
    public List<Region> probe(int[] query, int nprobe) {
        List<Region> ordered = new ArrayList<>(regions);
        ordered.sort((a, b) -> Integer.compare(a.distanceTo(query), b.distanceTo(query)));
        if (ordered.size() > nprobe) {
            return new ArrayList<>(ordered.subList(0, nprobe));
        }
        return ordered;
    }
}
