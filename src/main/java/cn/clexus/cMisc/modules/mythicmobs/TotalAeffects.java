package cn.clexus.cMisc.modules.mythicmobs;

import cn.clexus.cMisc.CMisc;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.core.skills.placeholders.types.EntityPlaceholder;

public class TotalAeffects implements EntityPlaceholder {

    @Override
    public String apply(AbstractEntity entity, String string) {
        CMisc.abnormalEffects.getDataStore().cleanupExpiredEffects();
        return String.valueOf(CMisc.abnormalEffects.getDataStore().getActiveEffectsForEntity(entity.getUniqueId()).size());
    }
}
