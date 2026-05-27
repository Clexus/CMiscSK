package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.bukkit.events.MythicSkillEvent;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class NoSkillInSpectator implements Listener {
    @EventHandler
    public void onSkillUse(MythicSkillEvent event) {
        if (event.getSkillMetadata().getCaster().getEntity().getBukkitEntity() instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
        }
    }
}
