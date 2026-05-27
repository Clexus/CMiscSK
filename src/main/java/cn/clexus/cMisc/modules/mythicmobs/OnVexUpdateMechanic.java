package cn.clexus.cMisc.modules.mythicmobs;

import cn.drcomo.events.PlayerVariableChangeEvent;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.Skill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.bukkit.utils.Events;
import io.lumine.mythic.core.skills.SkillExecutor;
import io.lumine.mythic.core.skills.auras.Aura;
import io.lumine.mythic.core.skills.variables.VariableRegistry;
import io.lumine.mythic.core.skills.variables.types.StringVariable;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.EventPriority;

import java.io.File;
import java.util.Optional;

public class OnVexUpdateMechanic extends Aura implements ITargetedEntitySkill {

    protected Optional<Skill> onUpdateSkill = Optional.empty();
    protected String onUpdateSkillName;

    public OnVexUpdateMechanic(SkillExecutor manager, File file, String line, MythicLineConfig mlc) {
        super(manager, file, line, mlc);
        this.onUpdateSkillName = mlc.getString(new String[]{"onvexupdateskill", "onupdateskill", "onvexupdate", "ovu", "ou"});
        this.getManager().queueSecondPass(() -> {
            if (onUpdateSkillName != null) {
                onUpdateSkill = this.getManager().getSkill(file, this, onUpdateSkillName);
            }
        });
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        new Tracker(skillMetadata, abstractEntity);
        return SkillResult.SUCCESS;
    }

    class Tracker extends AuraTracker {

        public Tracker(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
            super(skillMetadata.getCaster(), abstractEntity, skillMetadata);
            this.start();
        }

        @Override
        public void auraStart() {
            registerAuraComponent(Events.subscribe(PlayerVariableChangeEvent.class, EventPriority.HIGHEST)
                    .filter(this::isAuraHolder)
                    .handler(this::handleUpdate));
            executeAuraSkill(onStartSkill, skillMetadata);
        }

        private boolean isAuraHolder(PlayerVariableChangeEvent event) {
            return entity.isPresent() && event.getPlayer().getUniqueId().equals(entity.get().getUniqueId());
        }

        private void handleUpdate(PlayerVariableChangeEvent event) {
            if (entity.isEmpty()) {
                return;
            }

            OfflinePlayer offlinePlayer = event.getPlayer();
            SkillMetadata meta = skillMetadata.deepClone();
            meta.setTrigger(entity.get());

            VariableRegistry variables = meta.getVariables();
            putVar(variables, "id", event.getVariableKey());
            putVar(variables, "old-value", event.getOldValue());
            putVar(variables, "new-value", event.getNewValue());
            putVar(variables, "change-value", event.getChangeValue());
            putVar(variables, "reason", event.getReason());
            putVar(variables, "player", offlinePlayer.getName());

            if (executeTargetedAuraSkill(onUpdateSkill, meta, entity.get())) {
                consumeCharge();
            }
        }
    }

    private static void putVar(VariableRegistry variables, String key, Object value) {
        variables.put(key, new StringVariable(value == null ? "" : String.valueOf(value)));
    }
}


