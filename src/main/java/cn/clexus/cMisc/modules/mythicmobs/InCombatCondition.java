package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.skills.conditions.IEntityCondition;
import io.lumine.mythic.core.skills.SkillCondition;
import net.Indyuce.mmocore.MMOCore;
import org.bukkit.entity.Player;

public class InCombatCondition extends SkillCondition implements IEntityCondition {

    public InCombatCondition(String line) {
        super(line);
    }

    @Override
    public boolean check(AbstractEntity abstractEntity) {
        var entity = abstractEntity.getBukkitEntity();
        if(entity instanceof Player p){
            var data = MMOCore.plugin.playerDataManager.getOrNull(p);
            if(data != null){
                return data.isInCombat();
            }
        }
        return false;
    }
}
