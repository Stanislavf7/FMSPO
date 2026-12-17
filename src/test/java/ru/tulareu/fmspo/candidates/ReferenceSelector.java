package ru.tulareu.fmspo.candidates;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ReferenceSelector {

    private ReferenceSelector() {
    }

    static List<Integer> select(List<Item> catalog, List<int[]> centers, ColdStartQuery query) {
        int[] features = query.getFeatures();
        Map<Integer, Integer> regionOf = new LinkedHashMap<>();
        Map<Integer, List<Item>> members = new LinkedHashMap<>();
        for (int region = 1; region <= centers.size(); region++) {
            members.put(region, new ArrayList<>());
        }
        for (Item item : catalog) {
            int best = 1;
            int bestDistance = Integer.MAX_VALUE;
            for (int region = 1; region <= centers.size(); region++) {
                int distance = squared(centers.get(region - 1), item.getFeatures());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = region;
                }
            }
            regionOf.put(item.getId(), best);
            members.get(best).add(item);
        }

        List<Integer> order = new ArrayList<>(members.keySet());
        order.sort(Comparator.comparingInt(region -> squared(centers.get(region - 1), features)));
        int probed = Math.min(order.size(), Math.max(0, query.getNprobe()));

        List<Item> pool = new ArrayList<>();
        for (int region : order.subList(0, probed)) {
            pool.addAll(members.get(region));
        }

        List<Item> unique = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (Item item : pool) {
            if (query.isAllowed(item.getId()) && seen.add(item.getId())) {
                unique.add(item);
            }
        }
        unique.sort(Comparator.comparingInt(item -> squared(item.getFeatures(), features)));

        List<Integer> result = new ArrayList<>();
        Map<Integer, Integer> used = new HashMap<>();
        for (Item item : unique) {
            if (result.size() >= query.getBudget()) {
                break;
            }
            int region = regionOf.get(item.getId());
            int count = used.getOrDefault(region, 0);
            if (count >= query.getQuotaPerRegion()) {
                continue;
            }
            used.put(region, count + 1);
            result.add(item.getId());
        }
        return result;
    }

    static int squared(int[] left, int[] right) {
        int sum = 0;
        for (int i = 0; i < left.length; i++) {
            int difference = left[i] - right[i];
            sum += difference * difference;
        }
        return sum;
    }
}
