package cn.clexus.cMisc.modules.mythicmobs;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.bukkit.utils.text.Text;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class MobList {
    public static LiteralArgumentBuilder<CommandSourceStack> getCommand() {
        return Commands.literal("moblist")
                .executes(ctx -> {
                    if (!(ctx.getSource().getSender() instanceof Player)) {
                        ctx.getSource().getSender().sendPlainMessage("请以玩家身份执行此命令");
                        return 1;
                    }
                    LinkedHashMap<Map<String, String>, Integer> mobCount = getMapIntegerLinkedHashMap();
                    mobCount.entrySet().stream()
                            .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                            .forEach(entry -> {
                                entry.getKey().forEach((key, value) -> {
                                    value = value.substring(0, Math.max(0, value.indexOf("♥")));
                                    ctx.getSource().getSender().sendRichMessage((value.isEmpty() ? key : (value + "<reset><gray>(" + key + ")")) +"<gray>: <white>"+ entry.getValue());
                                });
                            });
                    return 1;
                });
    }

    private static @NonNull LinkedHashMap<Map<String, String>, Integer> getMapIntegerLinkedHashMap() {
        var allMobs = MythicBukkit.inst().getMobManager().getActiveMobs();
        Map<String, Map<String, String>> internalAndDisplay = new HashMap<>();
        LinkedHashMap<Map<String, String>, Integer> mobCount = new LinkedHashMap<>();
        allMobs.forEach(mob -> {
            String internalName = mob.getType().getInternalName();
            String displayName = mob.getType().getDisplayName() == null ? "" : mob.getType().getDisplayName().get(PlaceholderContext.builder().entity(mob.getEntity()).build());
            displayName = Text.replaceLegacy(displayName);
            internalAndDisplay.putIfAbsent(internalName, Map.of(internalName, displayName));
            mobCount.put(internalAndDisplay.get(internalName), mobCount.getOrDefault(internalAndDisplay.get(internalName), 0) + 1);
        });
        return mobCount;
    }
}
