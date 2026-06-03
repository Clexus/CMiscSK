package cn.clexus.cMisc.modules;

import cn.clexus.cMisc.CMisc;
import cn.clexus.mythicMobsAddon.addons.mechanics.TrueDamageMechanic;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.Indyuce.mmocore.MMOCore;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;

public class WorldAttributes extends PlaceholderExpansion implements Listener {
    Map<UUID, List<ScheduledTask>> taskMap = new HashMap<>();
    private static YamlConfiguration config;

    public static void init(CMisc plugin) {
        plugin.saveResource("radiation/worlds.yml", false);
        File configFile = new File(plugin.getDataFolder(), "radiation/worlds.yml");
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    @EventHandler
    public void onWorldChangeTo(PlayerChangedWorldEvent e) {
        var p = e.getPlayer();
        var w = p.getWorld();
        // cancel any existing radiation tasks for this player first (prevents duplicates when moving between radiation worlds)
        var existing = taskMap.getOrDefault(p.getUniqueId(), new ArrayList<>());
        existing.forEach(ScheduledTask::cancel);
        existing.clear();

        // find a matching key in the config for this world (config keys act as substrings to match world names)
        String key = getConfigKeyForWorld(w.getName());
        if (key != null) {
            double gravity = getGravityForKey(key);
            var task = p.getScheduler().runAtFixedRate(CMisc.instance, t -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0, false, false));
                doRadiationDamage(p, key);
            }, null, 1, 20);
            taskMap.computeIfAbsent(e.getPlayer().getUniqueId(), k -> new ArrayList<>()).add(task);

            // apply per-world gravity if provided
            NamespacedKey nk = NamespacedKey.fromString(key);
            try {
                var gravityAttr = p.getAttribute(Attribute.GRAVITY);
                if (gravityAttr != null && nk != null && gravityAttr.getModifier(nk) == null) {
                    gravityAttr.addTransientModifier(new AttributeModifier(nk, gravity, AttributeModifier.Operation.ADD_NUMBER));
                }
            } catch (Exception ignored) {
                // some servers/versions may not support gravity attribute — ignore safely
            }
        }
    }

    private void doRadiationDamage(Player p, String worldName) {
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR || p.hasPermission("cmisc.bypass.radiation")) {
            return;
        }
        double v = MMOCore.plugin.playerDataManager.get(p).getStats().getStat("CUSTOM_RESISTANCE");
        double radiation = getRadiation(p, worldName);
        var maxHpAttr = p.getAttribute(Attribute.MAX_HEALTH);
        double maxHp = (maxHpAttr != null) ? maxHpAttr.getValue() : 20.0;
        double dmg = Math.max(0, (radiation - v) * 0.02 * maxHp);
        if (dmg > 0) {
            TrueDamageMechanic.applyTrueDamage(p, p, dmg, true, false);
        }
    }

    @EventHandler
    public void onWorldChangeFrom(PlayerChangedWorldEvent e) {
        var p = e.getPlayer();
        var w = p.getWorld();
        // If the destination world is not a configured radiation world, cancel any radiation tasks and remove effects/modifiers
        String key = getConfigKeyForWorld(w.getName());
        if (key == null) {
            var tasks = taskMap.getOrDefault(p.getUniqueId(), new ArrayList<>());
            tasks.forEach(ScheduledTask::cancel);
            tasks.clear();
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            var gravityAttr = p.getAttribute(Attribute.GRAVITY);
            if (gravityAttr != null) {
                gravityAttr.getModifiers().forEach(gravityAttr::removeModifier);
            }
        }
    }

    @Override
    public @NotNull String getIdentifier() {
        return "radiation";
    }

    @Override
    public @NotNull String getAuthor() {
        return "who";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        return String.valueOf(getRadiation(player, params));
    }

    private double getRadiation(Player player, String worldName) {
        String world = worldName;
        if (world == null || world.isEmpty()) {
            world = player.getWorld().getName();
        }

        // normalize by trimming instance suffixes (e.g. world_1 -> world)
        if (world.indexOf('_') != -1) {
            world = world.substring(0, world.indexOf('_'));
        }

        String key = getConfigKeyForWorld(world);
        if (key == null) return 0.0;
        return config.getDouble(key + ".radiation", 0);
    }

    private double getGravityForKey(String key) {
        if (key == null || key.isEmpty()) return 0.0;
        return config.getDouble(key + ".gravity", 0.0);
    }

    /**
     * Return the first config key whose name is contained in the given worldName (case-insensitive).
     * e.g. key "ckjy" matches world name "ckjy_1" or "my_ckjy_world".
     */
    private String getConfigKeyForWorld(String worldName) {
        if (worldName == null) return null;
        String normalized = worldName;
        if (normalized.indexOf('_') != -1) {
            normalized = normalized.substring(0, normalized.indexOf('_'));
        }
        normalized = normalized.toLowerCase(Locale.ROOT);
        for (String k : config.getKeys(false)) {
            if (k == null) continue;
            if (normalized.contains(k.toLowerCase(Locale.ROOT)) || worldName.toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT))) {
                return k;
            }
        }
        return null;
    }
}
