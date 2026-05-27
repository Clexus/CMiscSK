package cn.clexus.cMisc.modules.mythicmobs;

import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.ThreadSafetyLevel;
import io.lumine.mythic.api.skills.placeholders.PlaceholderDouble;
import io.lumine.mythic.core.skills.SkillExecutor;
import io.lumine.mythic.core.skills.SkillMechanic;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import net.Indyuce.mmocore.MMOCore;
import net.Indyuce.mmocore.api.player.PlayerData;
import net.Indyuce.mmocore.api.player.profess.resource.PlayerResource;
import net.Indyuce.mmocore.api.quest.trigger.ManaTrigger;
import org.bukkit.entity.Player;

import java.io.File;

public class MMOResourceMechanic extends SkillMechanic implements ITargetedEntitySkill {
    private final ManaTrigger.Operation operation;
    private final PlaceholderDouble amount;
    private final PlayerResource resourceType;

    public MMOResourceMechanic(SkillExecutor manager, File file, String line, MythicLineConfig mlc) {
        super(manager, file, line, mlc);
        this.operation = mlc.getEnum(new String[]{"operation", "op", "o"}, ManaTrigger.Operation.class, ManaTrigger.Operation.GIVE);
        this.resourceType = mlc.getEnum(new String[]{"resource", "r"}, PlayerResource.class, PlayerResource.MANA);
        this.amount = PlaceholderDouble.of(mlc.getString(new String[]{"amount", "a", "v"}, "0"));
        this.threadSafetyLevel = ThreadSafetyLevel.SYNC_ONLY;
        this.forceSync = true;
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        var ent = abstractEntity.getBukkitEntity();
        if(!(ent instanceof Player p)) return SkillResult.INVALID_TARGET;
        PlayerData data = MMOCore.plugin.playerDataManager.getOrNull(p);
        if(data == null) return SkillResult.INVALID_TARGET;
        resourceType.getConsumer(operation).accept(data, amount.get(PlaceholderContext.builder().caster(skillMetadata.getCaster()).entity(abstractEntity).build()));
        return SkillResult.SUCCESS;
    }

}
