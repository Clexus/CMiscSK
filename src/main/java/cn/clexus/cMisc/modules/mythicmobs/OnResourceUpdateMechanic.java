package cn.clexus.cMisc.modules.mythicmobs;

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
import net.Indyuce.mmocore.api.event.PlayerResourceUpdateEvent;
import org.bukkit.event.EventPriority;

import java.io.File;
import java.util.Optional;

public class OnResourceUpdateMechanic extends Aura implements ITargetedEntitySkill {

    protected Optional<Skill> onUpdateSkill = Optional.empty();
    protected String onUpdateSkillName;
    protected boolean cancelEvent;

    public OnResourceUpdateMechanic(SkillExecutor manager, File file, String line, MythicLineConfig mlc) {
        super(manager, file, line, mlc);
        this.onUpdateSkillName = mlc.getString(new String[]{"onresourceupdateskill", "onupdateskill", "onresourceupdate", "oru", "ou"});
        this.cancelEvent = mlc.getBoolean(new String[]{"cancelevent", "ce"}, false);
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
            registerAuraComponent(Events.subscribe(PlayerResourceUpdateEvent.class, EventPriority.HIGHEST)
                    .filter(event -> !event.isCancelled())
                    .filter(this::isAuraHolder)
                    .handler(this::handleUpdate));
            executeAuraSkill(onStartSkill, skillMetadata);
        }

        private boolean isAuraHolder(PlayerResourceUpdateEvent event) {
            return entity.isPresent() && event.getPlayer().getUniqueId().equals(entity.get().getUniqueId());
        }

        private void handleUpdate(PlayerResourceUpdateEvent event) {
            if (entity.isEmpty()) {
                return;
            }

            SkillMetadata meta = skillMetadata.deepClone();
            meta.setTrigger(entity.get());

            VariableRegistry variables = meta.getVariables();
            putVar(variables, "resource", event.getResource().name());
            putVar(variables, "amount", event.getDifference());
            putVar(variables, "difference", event.getDifference());
            putVar(variables, "new-amount", event.getNewAmount());
            putVar(variables, "original-new-amount", event.getOriginalNewAmount());
            putVar(variables, "old-amount", event.getOldAmount());
            putVar(variables, "reason", event.getReason());
            putVar(variables, "player", event.getPlayer().getName());

            if (executeTargetedAuraSkill(onUpdateSkill, meta, entity.get())) {
                consumeCharge();
            }

            if (cancelEvent) {
                event.setCancelled(true);
            }
        }
    }

    private static void putVar(VariableRegistry variables, String key, Object value) {
        variables.put(key, new StringVariable(value == null ? "" : String.valueOf(value)));
    }
}


