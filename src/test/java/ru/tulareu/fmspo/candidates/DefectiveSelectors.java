package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DefectiveSelectors {

    private DefectiveSelectors() {
    }

    static List<Item> withoutQuota(Index index, ColdStartQuery query) {
        return core(index, query, false, true, true);
    }

    static List<Item> withoutBlockedFilter(Index index, ColdStartQuery query) {
        return core(index, query, true, false, true);
    }

    static List<Item> withoutDuplicatesFilter(Index index, ColdStartQuery query) {
        return core(index, query, true, true, false);
    }

    static List<Item> withoutFinalCheck(Index index, ColdStartQuery query) {
        return core(index, query, true, true, true);
    }

    private static List<Item> core(Index index, ColdStartQuery query, boolean applyQuota,
                                   boolean applyBlocked, boolean applyDuplicates) {
        List<Index.Region> probed = index.probe(query.getFeatures(), query.getNprobe());
        List<Item> pool = new ArrayList<>();
        for (Index.Region region : probed) {
            for (Integer itemId : region.getItemIds()) {
                pool.add(index.getItem(itemId));
            }
        }

        List<Item> unique = new ArrayList<>();
        Map<Integer, Integer> regionOfKept = new LinkedHashMap<>();
        Set<Integer> seen = new HashSet<>();
        for (Item item : pool) {
            if (applyBlocked && !query.isAllowed(item.getId())) {
                continue;
            }
            if (applyDuplicates && !seen.add(item.getId())) {
                continue;
            }
            if (!applyDuplicates) {
                seen.add(item.getId());
            }
            unique.add(item);
            regionOfKept.put(item.getId(), index.getRegionOf(item.getId()));
        }

        int[] features = query.getFeatures();
        unique.sort(Comparator.comparingInt(item -> item.distanceTo(features)));

        List<Item> result = new ArrayList<>();
        Map<Integer, Integer> usage = new LinkedHashMap<>();
        for (Item item : unique) {
            if (result.size() >= query.getBudget()) {
                continue;
            }
            int regionId = regionOfKept.get(item.getId());
            int used = usage.getOrDefault(regionId, 0);
            if (applyQuota && used >= query.getQuotaPerRegion()) {
                continue;
            }
            usage.put(regionId, used + 1);
            result.add(item);
        }
        return result;
    }
}
