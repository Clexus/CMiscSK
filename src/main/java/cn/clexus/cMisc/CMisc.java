package cn.clexus.cMisc;

import cn.clexus.cMisc.modules.RespawnCommand;
import cn.clexus.cMisc.modules.WorldAttributes;
import cn.clexus.cMisc.modules.mythicmobs.HexFrom;
import cn.clexus.cMisc.modules.mythicmobs.MobList;
import cn.clexus.cMisc.modules.mythicmobs.RandomHex;
import cn.clexus.cMisc.modules.mythicmobs.TotalAeffects;
import cn.clexus.cMisc.modules.mythicmobs.vex.CasterVexVariables;
import cn.clexus.cMisc.modules.mythicmobs.vex.GlobalVexVariables;
import cn.clexus.cMisc.modules.mythicmobs.vex.OtherVexVariables;
import cn.clexus.cMisc.modules.mythicmobs.vex.TargetVexVariables;
import cn.drcomo.DrcomoVEX;
import cn.drcomo.managers.PlayerVariablesManager;
import cn.drcomo.managers.ServerVariablesManager;
import com.baimo.jwabnormaleffects.JWAbnormalEffects;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.core.skills.CustomComponentRegistry;
import io.lumine.mythic.core.skills.placeholders.PlaceholderExecutor;
import io.lumine.mythic.lib.api.item.NBTItem;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public final class CMisc extends JavaPlugin {

    public static CMisc instance;
    public static PlayerVariablesManager playerVariablesManager;
    public static ServerVariablesManager globalVariablesManager;
    public static JWAbnormalEffects abnormalEffects;

    @Override
    public void onLoad() {

    }

    @Override
    public void onEnable() {
        instance = this;
        playerVariablesManager = DrcomoVEX.getInstance().getPlayerVariablesManager();
        globalVariablesManager = DrcomoVEX.getInstance().getServerVariablesManager();
        registerAllListeners();
        PlaceholderExecutor placeholderManager = MythicBukkit.inst().getPlaceholderManager();
        placeholderManager.register("target.aeffects", new TotalAeffects());
        placeholderManager.register("random.hex", new RandomHex());
        placeholderManager.register("hex.from", new HexFrom());
        placeholderManager.register("other.vex", new OtherVexVariables());
        placeholderManager.register("caster.vex", new CasterVexVariables());
        placeholderManager.register("target.vex", new TargetVexVariables());
        placeholderManager.register("global.vex", new GlobalVexVariables());
        new CustomComponentRegistry(this, new ArrayList<>())
                .registerCustomComponent(
                        CustomComponentRegistry.MythicComponentType.PLACEHOLDER,
                        "cn.clexus.cMisc.modules.mythicmobs.placeholders"
                );
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, r -> {
            r.registrar().register(MobList.getCommand().build());
            r.registrar().register(Commands.literal("cmisc")
                    .requires(ctx -> ctx.getSender().hasPermission("cmisc.admin"))
                    .then(RespawnCommand.getCommand())
                    .build()
            );
        });
        abnormalEffects = (JWAbnormalEffects) CMisc.instance.getServer().getPluginManager().getPlugin("JWAbnormalEffects");
        WorldAttributes.init(this);
        new WorldAttributes().register();
    }


    private void registerAllListeners() {
        String basePath = "cn.clexus.cMisc.modules".replace('.', '/') + "/";
        try (JarFile jarFile = new JarFile(getFile())) {
            Enumeration<JarEntry> entries = jarFile.entries();

            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();

                if (entry.isDirectory()
                        || !entryName.startsWith(basePath)
                        || !entryName.endsWith(".class")
                        || entryName.contains("$")) {
                    continue;
                }

                String className = entryName
                        .substring(0, entryName.length() - 6)
                        .replace('/', '.');

                try {
                    Class<?> clazz = Class.forName(className, false, getClassLoader());

                    if (!Listener.class.isAssignableFrom(clazz)
                            || clazz.isInterface()
                            || clazz.isAnnotation()
                            || clazz.isEnum()
                            || Modifier.isAbstract(clazz.getModifiers())) {
                        continue;
                    }

                    var constructor = clazz.getDeclaredConstructor();
                    if (!constructor.trySetAccessible()) {
                        continue;
                    }

                    Listener listener = (Listener) constructor.newInstance();
                    getServer().getPluginManager().registerEvents(listener, this);
                } catch (Throwable ignored) {
                }
            }
        } catch (IOException ignored) {
        }

    }


    @Override
    public void onDisable() {
        //nothing
    }

    public static boolean hasItem(Player p, String id) {
        for (var item : p.getInventory()) {
            if (item != null && !item.isEmpty()) {
                if (idEquals(item, id)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean idEquals(@Nullable ItemStack item, @NotNull String id) {
        if (item == null) return false;
        var nbtItem = NBTItem.get(item);
        if (nbtItem == null) return false;
        return idEquals(nbtItem, id);
    }

    public static boolean idEquals(@Nullable NBTItem nbtItem, @NotNull String id) {
        if (nbtItem == null) return false;
        return nbtItem.getString("MMOITEMS_ITEM_ID").equalsIgnoreCase(id);
    }
}
