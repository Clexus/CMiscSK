package cn.clexus.cMisc.modules.mythicmobs;

import cn.clexus.cMisc.CMisc;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.ThreadSafetyLevel;
import io.lumine.mythic.api.skills.placeholders.PlaceholderInt;
import io.lumine.mythic.api.skills.placeholders.PlaceholderString;
import io.lumine.mythic.core.skills.SkillExecutor;
import io.lumine.mythic.core.skills.SkillMechanic;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;

import java.io.File;

/**
 * MythicMobs mechanic to apply JWAbnormalEffects to a target.
 * Usage: aeffects{e=id;d=time}
 * - e: effect id.
 * - d: duration (int, seconds).
 * The caster passed to JWAbnormalEffects must be a Player; if the caster is not a Player the skill returns INVALID_TARGET.
 */
public class AEffectMechanic extends SkillMechanic implements ITargetedEntitySkill {

    private final PlaceholderString effectId;
    private final PlaceholderInt duration;

    public AEffectMechanic(SkillExecutor manager, File file, String line, MythicLineConfig mlc) {
        super(manager, file, line, mlc);
        this.effectId = mlc.getPlaceholderString(new String[]{"e", "effect", "id"}, "judu");
        this.duration = mlc.getPlaceholderInteger(new String[]{"d", "duration"}, "10");
        this.threadSafetyLevel = ThreadSafetyLevel.SYNC_ONLY;
        this.forceSync = true;
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        var casterEntity = skillMetadata.getCaster().getEntity();
        if (casterEntity == null) return SkillResult.INVALID_TARGET;
        var bukkitCaster = casterEntity.getBukkitEntity();

        var bukkitTarget = abstractEntity.getBukkitEntity();
        if (bukkitTarget == null) return SkillResult.INVALID_TARGET;

        var context = PlaceholderContext.builder().caster(skillMetadata.getCaster()).entity(abstractEntity).build();

        String ef = effectId.get(context).trim();
        if (ef.isEmpty()) {
            return SkillResult.INVALID_CONFIG;
        }

        int d = duration.get(context);

        CMisc.abnormalEffects.getEffectEngine().applyEffect(bukkitTarget, bukkitCaster, ef, d);

        return SkillResult.SUCCESS;
    }
}





