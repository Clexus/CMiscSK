package cn.clexus.cMisc.utils;

import org.bukkit.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Cooldown {
    private static final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public static void setCooldown(UUID uuid, String id, long cooldown) {
        long expireTime = System.currentTimeMillis() + cooldown;
        cooldowns.computeIfAbsent(uuid, k -> new HashMap<>()).put(id, expireTime);
    }

    public static long getCooldown(UUID uuid, String id) {
        if (cooldowns.containsKey(uuid) && cooldowns.get(uuid).containsKey(id)) {
            long expireTime = cooldowns.get(uuid).get(id);
            long remaining = expireTime - System.currentTimeMillis();
            return Math.max(remaining, 0);
        }
        return 0;
    }

    public static long addCooldown(UUID uuid, String id, long cooldown) {
        long remaining = getCooldown(uuid, id);
        long newCooldown = remaining + cooldown;
        setCooldown(uuid, id, newCooldown);
        return newCooldown;
    }

    public static boolean isOnCooldown(UUID uuid, String id) {
        if(cooldowns.containsKey(uuid) && cooldowns.get(uuid).containsKey(id)) {
            long expireTime = cooldowns.get(uuid).get(id);
            if (System.currentTimeMillis() >= expireTime) {
                cooldowns.get(uuid).remove(id);
                if (cooldowns.get(uuid).isEmpty()) {
                    cooldowns.remove(uuid);
                }
                return false;
            }
        }
        return getCooldown(uuid, id) > 0;
    }

    public static void setCooldown(Entity entity, String id, long cooldown) {
        setCooldown(entity.getUniqueId(), id, cooldown);
    }
    public static long getCooldown(Entity entity, String id) {
        return getCooldown(entity.getUniqueId(), id);
    }
    public static long addCooldown(Entity entity, String id, long cooldown) {
        return addCooldown(entity.getUniqueId(), id, cooldown);
    }
    public static boolean isOnCooldown(Entity entity, String id) {
        return isOnCooldown(entity.getUniqueId(), id);
    }

}
