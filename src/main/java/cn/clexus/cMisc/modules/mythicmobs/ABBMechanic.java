package cn.clexus.cMisc.modules.mythicmobs;

import com.baimo.attributebinder.cache.CacheManager;
import com.baimo.attributebinder.service.AttributeApplier;
import com.baimo.attributebinder.storage.AttributeBinderContext;
import com.baimo.attributebinder.storage.StorageManager;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.placeholders.PlaceholderBoolean;
import io.lumine.mythic.api.skills.placeholders.PlaceholderDouble;
import io.lumine.mythic.api.skills.placeholders.PlaceholderInt;
import io.lumine.mythic.api.skills.placeholders.PlaceholderString;
import io.lumine.mythic.core.skills.SkillExecutor;
import io.lumine.mythic.core.skills.SkillMechanic;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

public class ABBMechanic extends SkillMechanic implements ITargetedEntitySkill {

    private final PlaceholderString mode;
    private final PlaceholderString attr;
    private final PlaceholderDouble value;
    private final PlaceholderBoolean percent;
    private final PlaceholderString key;
    private final PlaceholderInt duration;
    private final PlaceholderBoolean memOnly;
    private final PlaceholderDouble max;

    public ABBMechanic(SkillExecutor manager, File file, String skill, MythicLineConfig mlc) {
        super(manager, file, skill, mlc);
        this.mode = mlc.getPlaceholderString(new String[]{"mode", "m"}, "replace");
        this.attr = mlc.getPlaceholderString(new String[]{"attr", "a"}, "MAX_HEALTH");
        this.value = mlc.getPlaceholderDouble(new String[]{"value", "v"}, 0);
        this.key = mlc.getPlaceholderString(new String[]{"key", "k"}, "DEFAULT");
        this.duration = mlc.getPlaceholderInteger(new String[]{"duration", "d", "exp"}, -1);
        this.memOnly = mlc.getPlaceholderBoolean(new String[]{"memonly", "mo", "mem"}, true);
        this.percent = mlc.getPlaceholderBoolean(new String[]{"percent", "per", "p"}, false);
        this.max = mlc.getPlaceholderDouble(new String[]{"max", "mx"}, -1.0);
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        if (!abstractEntity.isPlayer()) return SkillResult.INVALID_TARGET;

        Player player = (Player) abstractEntity.getBukkitEntity();
        UUID uuid = player.getUniqueId();

        boolean bPercent = percent.get(skillMetadata, abstractEntity);
        double dValue = value.get(skillMetadata, abstractEntity);

        String sMode = mode.get(skillMetadata, abstractEntity).toLowerCase();
        String sAttr = attr.get(skillMetadata, abstractEntity).toUpperCase();
        String sKey = key.get(skillMetadata, abstractEntity);
        long iDuration = duration.get(skillMetadata, abstractEntity);
        boolean bMemOnly = memOnly.get(skillMetadata, abstractEntity);
        double dMax = max.get(skillMetadata, abstractEntity);

        switch (sMode) {
            case "give":
                handleGive(uuid, sAttr, dValue, sKey, iDuration, bMemOnly, dMax, bPercent);
                break;
            case "replace":
                handleReplace(uuid, sAttr, dValue, sKey, iDuration, bMemOnly, dMax, bPercent);
                break;
            case "remove":
                handleRemove(player, sAttr, sKey);
                break;
            default:
                return SkillResult.ERROR;
        }

        return SkillResult.SUCCESS;
    }

    private void handleGive(UUID uuid, String stat, double val, String keyId, long expireTicks, boolean memoryOnly, double maxValue, boolean percent) {
        double oldVal = CacheManager.getAttribute(uuid, stat, keyId);
        CacheManager.Entry entry = (CacheManager.Entry) ((Map<?, ?>) CacheManager.snapshot(uuid).getOrDefault(stat, Collections.emptyMap())).get(keyId);

        boolean oldPercent = entry != null && entry.isPercent();
        // 如果百分比状态一致则叠加，否则视为新值覆盖
        double candidate = (entry != null && oldPercent == percent) ? oldVal + val : val;
        double newVal = (maxValue >= 0) ? Math.min(candidate, maxValue) : candidate;

        long oldExpire = CacheManager.getExpireTicks(uuid, stat, keyId);
        long newExpire = calculateExpire(oldExpire, expireTicks, true);

        CacheManager.setAttribute(uuid, stat, keyId, newVal, percent, memoryOnly, newExpire);
        AttributeApplier.apply(uuid, stat, keyId, newVal, percent);
    }

    private void handleReplace(UUID uuid, String stat, double val, String keyId, long expireTicks, boolean memoryOnly, double maxValue, boolean percent) {
        double newVal = (maxValue >= 0) ? Math.min(val, maxValue) : val;
        long oldExpire = CacheManager.getExpireTicks(uuid, stat, keyId);
        // replace 模式通常直接覆盖过期时间
        long newExpire = calculateExpire(oldExpire, expireTicks, true);

        CacheManager.setAttribute(uuid, stat, keyId, newVal, percent, memoryOnly, newExpire);
        AttributeApplier.apply(uuid, stat, keyId, newVal, percent);
    }

    private void handleRemove(Player player, String stat, String keyId) {
        UUID uuid = player.getUniqueId();
        StorageManager storage = AttributeBinderContext.getStorage();

        if ("key".equalsIgnoreCase(stat)) {
            CacheManager.snapshot(uuid).keySet().forEach((s) -> CacheManager.removeAttribute(uuid, s, keyId));
            AttributeApplier.removeKey(uuid, keyId);
            storage.deleteAttributesByKey(uuid, keyId);
        } else if ("all".equalsIgnoreCase(stat)) {
            CacheManager.clear(uuid);
            AttributeApplier.removeAll(uuid);
            storage.deleteAllAttributes(uuid);
        } else {
            if (keyId == null || keyId.isEmpty() || "null".equalsIgnoreCase(keyId)) {
                ((Map<?,?>) CacheManager.snapshot(uuid).getOrDefault(stat, Collections.emptyMap())).keySet().forEach((k) -> CacheManager.removeAttribute(uuid, stat, k.toString()));
                AttributeApplier.removeStat(uuid, stat);
                storage.deleteAttribute(uuid, stat, null);
            } else {
                CacheManager.removeAttribute(uuid, stat, keyId);
                AttributeApplier.remove(uuid, stat, keyId);
                storage.deleteAttribute(uuid, stat, keyId);
            }
        }
    }

    private long calculateExpire(long oldTicks, long configTicks, boolean replaceExpire) {
        if (configTicks == -1L) return -1L;
        if (configTicks == 0L) return 0L;
        if (configTicks > 0L) {
            return (replaceExpire || oldTicks <= 0L) ? configTicks : oldTicks + configTicks;
        }
        return oldTicks;
    }
}