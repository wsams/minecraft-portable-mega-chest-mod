package com.wjsams.portablemegachest.advancement;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.advancements.triggers.PlayerTrigger;

/**
 * Advancement criteria for mod actions that have no vanilla trigger. Each loader registers
 * {@link #ALL} under {@code Registries.TRIGGER_TYPE} as {@code portablemegachest:<name>}.
 */
public final class ModTriggers {
    public static final PlayerTrigger OPEN_CONSOLE = new PlayerTrigger();
    public static final PlayerTrigger PACK_NETWORK = new PlayerTrigger();
    public static final PlayerTrigger LOCK_STORAGE = new PlayerTrigger();
    public static final PlayerTrigger BIND_LOCATOR = new PlayerTrigger();
    public static final PlayerTrigger DEATH_RECOVERY = new PlayerTrigger();

    public static final Map<String, PlayerTrigger> ALL = new LinkedHashMap<>();

    static {
        ALL.put("open_console", OPEN_CONSOLE);
        ALL.put("pack_network", PACK_NETWORK);
        ALL.put("lock_storage", LOCK_STORAGE);
        ALL.put("bind_locator", BIND_LOCATOR);
        ALL.put("death_recovery", DEATH_RECOVERY);
    }

    private ModTriggers() {}
}
