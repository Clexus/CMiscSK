package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.bukkit.events.MythicConditionLoadEvent;
import io.lumine.mythic.bukkit.events.MythicMechanicLoadEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class MythicListener implements Listener {
    @EventHandler
    public void onMechanicLoad(MythicMechanicLoadEvent event) {
        var n = event.getMechanicName();
        var a = event.getContainer().getManager();
        var b = event.getContainer().getFile();
        var c = event.getConfig().getLine();
        var d = event.getConfig();
        if (eq(n, "abb")) {
            event.register(new ABBMechanic(a, b, c, d));
        } else if (eq(n, "vex")) {
            event.register(new VexMechanic(a, b, c, d));
        } else if (eq(n, "mmoresource", "resource")) {
            event.register(new MMOResourceMechanic(a, b, c, d));
        } else if (eq(n, "onresourceupdate", "onresource", "oru")) {
            event.register(new OnResourceUpdateMechanic(a, b, c, d));
        } else if (eq(n, "onvexupdate", "onvex", "ovu")) {
            event.register(new OnVexUpdateMechanic(a, b, c, d));
        } else if (eq(n, "aeffect", "aeffects")) {
            event.register(new AEffectMechanic(a, b, c, d));
        }
    }

    @EventHandler
    public void onConditionLoad(MythicConditionLoadEvent event) {
        String name = event.getConditionName();
        if (eq(name, "inmmocombat")) {
            event.register(new InCombatCondition(event.getConfig().getLine()));
        }
    }

    public static boolean eq(String a, String... strings) {
        for (String s : strings) {
            if (a.equalsIgnoreCase(s)) {
                return true;
            }
        }
        return false;
    }
}
