package com.wjsams.portablemegachest.util;

import java.util.Locale;

import net.minecraft.world.item.ItemStack;

/**
 * Shared GUI search matching for mega chest / console inventories.
 * Matching is case-insensitive substring against the stack's hover name and registry id.
 */
public final class ItemSearch {
    private ItemSearch() {}

    /** Normalize a typed query the same way menus do before filtering. */
    public static String normalizeQuery(String query) {
        if (query == null) {
            return "";
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 64) {
            return normalized.substring(0, 64);
        }
        return normalized;
    }

    /**
     * Pure string match used by unit tests and by {@link #matches(ItemStack, String)}.
     * Empty query matches everything. Query is normalized (trim + lower + length cap).
     */
    public static boolean matches(String displayName, String registryId, String query) {
        String normalizedQuery = normalizeQuery(query);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String name = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);
        if (name.contains(normalizedQuery)) {
            return true;
        }
        String id = registryId == null ? "" : registryId.toLowerCase(Locale.ROOT);
        return id.contains(normalizedQuery);
    }

    public static boolean matches(ItemStack stack, String query) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return matches(
                stack.getHoverName().getString(),
                stack.typeHolder().getRegisteredName(),
                query);
    }
}
