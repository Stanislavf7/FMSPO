package ru.tulareu.fmspo.candidates;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

final class BrokenIndexes {

    private BrokenIndexes() {
    }

    static void split(Index index, int itemId, int extraRegionId) {
        itemIds(index, extraRegionId).add(itemId);
    }

    static void addGhost(Index index, int regionId, int ghostId) {
        itemIds(index, regionId).add(ghostId);
    }

    static void drop(Index index, int itemId) {
        for (Index.Region region : index.getRegions()) {
            itemIds(index, region.getRegionId()).removeIf(id -> id == itemId);
        }
    }

    static void moveLabel(Index index, int itemId, int regionId) {
        itemRegion(index).put(itemId, regionId);
    }

    @SuppressWarnings("unchecked")
    private static List<Integer> itemIds(Index index, int regionId) {
        try {
            Index.Region region = index.getRegions().get(regionId - 1);
            Field field = Index.Region.class.getDeclaredField("itemIds");
            field.setAccessible(true);
            return (List<Integer>) field.get(region);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> itemRegion(Index index) {
        try {
            Field field = Index.class.getDeclaredField("itemRegion");
            field.setAccessible(true);
            return (Map<Integer, Integer>) field.get(index);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
