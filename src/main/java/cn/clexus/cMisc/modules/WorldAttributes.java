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
        if (w.getName().contains("ckjy")) {
            var task = p.getScheduler().runAtFixedRate(CMisc.instance, t -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0, false, false));
                doRadiationDamage(p, w.getName());
            }, null, 1, 20);
            taskMap.computeIfAbsent(e.getPlayer().getUniqueId(), k -> new ArrayList<>()).add(task);
            if(p.getAttribute(Attribute.GRAVITY).getModifier(NamespacedKey.fromString("ckjy")) == null) {
                p.getAttribute(Attribute.GRAVITY).addTransientModifier(new AttributeModifier(NamespacedKey.fromString("ckjy"), -0.06, AttributeModifier.Operation.ADD_NUMBER));
            }
        }
    }

    private void doRadiationDamage(Player p, String worldName) {
        if(p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR || p.hasPermission("cmisc.bypass.radiation")) {
            return;
        }
        double v = MMOCore.plugin.playerDataManager.get(p).getStats().getStat("CUSTOM_RESISTANCE");
        double radiation = getRadiation(p, worldName);
        double maxHp = p.getAttribute(Attribute.MAX_HEALTH).getValue();
        double dmg = Math.max(0, (radiation - v) * 0.02 * maxHp);
        if (dmg > 0) {
            TrueDamageMechanic.applyTrueDamage(p, p, dmg, true, false);
        }
    }

    @EventHandler
    public void onWorldChangeFrom(PlayerChangedWorldEvent e) {
        var p = e.getPlayer();
        var w = p.getWorld();
        if (w.getName().equalsIgnoreCase("lobby") || w.getName().equalsIgnoreCase("world")) {
            var tasks = taskMap.getOrDefault(p.getUniqueId(), new ArrayList<>());
            tasks.forEach(ScheduledTask::cancel);
            tasks.clear();
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            p.getAttribute(Attribute.GRAVITY).getModifiers().forEach(m -> p.getAttribute(Attribute.GRAVITY).removeModifier(m));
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
        if (worldName.isEmpty()) {
            world = player.getWorld().getName();
        }
        if (world.indexOf('_') != -1) {
            world = world.substring(0, world.indexOf('_'));
        }
        return config.getDouble(world, 0);
    }
}
