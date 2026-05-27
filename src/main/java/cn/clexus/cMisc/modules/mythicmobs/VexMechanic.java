package cn.clexus.cMisc.modules.mythicmobs;

import cn.drcomo.DrcomoVEX;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.placeholders.PlaceholderString;
import io.lumine.mythic.core.skills.SkillExecutor;
import io.lumine.mythic.core.skills.SkillMechanic;
import org.bukkit.entity.Player;

import java.io.File;

public class VexMechanic extends SkillMechanic implements ITargetedEntitySkill {

    private final PlaceholderString mode;   // get, set, add, remove, reset
    private final PlaceholderString varID;  // 变量ID
    private final PlaceholderString value;  // 数值
    private final PlaceholderString scope;  // player 或 global

    public VexMechanic(SkillExecutor manager, File file, String line, MythicLineConfig mlc) {
        super(manager, file, line, mlc);
        this.mode = mlc.getPlaceholderString(new String[]{"mode", "m"}, "add");
        this.varID = mlc.getPlaceholderString(new String[]{"variable", "var", "n", "id"}, "test");
        this.value = mlc.getPlaceholderString(new String[]{"value", "val", "v"}, "0");
        this.scope = mlc.getPlaceholderString(new String[]{"scope", "s"}, "player");
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        // 解析占位符
        String sMode = mode.get(skillMetadata, abstractEntity).toLowerCase();
        String sVar = varID.get(skillMetadata, abstractEntity);
        String sValue = value.get(skillMetadata, abstractEntity);
        String sScope = scope.get(skillMetadata, abstractEntity).toLowerCase();

        // 获取插件实例及其 Manager
        DrcomoVEX vexPlugin = DrcomoVEX.getInstance();

        if ("global".equals(sScope)) {
            handleGlobalOp(vexPlugin, sMode, sVar, sValue);
        } else {
            if (!abstractEntity.isPlayer()) return SkillResult.INVALID_TARGET;
            Player player = (Player) abstractEntity.getBukkitEntity();
            handlePlayerOp(vexPlugin, player, sMode, sVar, sValue);
        }

        return SkillResult.SUCCESS;
    }

    private void handlePlayerOp(DrcomoVEX plugin, Player player, String mode, String var, String val) {
        var manager = plugin.getPlayerVariablesManager();
        switch (mode) {
            case "set":
                manager.setPlayerVariable(player, var, val);
                break;
            case "add":
            case "give":
                manager.addPlayerVariable(player, var, val);
                break;
            case "remove":
                manager.removePlayerVariable(player, var, val);
                break;
            case "reset":
                manager.resetPlayerVariable(player, var);
                break;
        }
    }

    private void handleGlobalOp(DrcomoVEX plugin, String mode, String var, String val) {
        var manager = plugin.getServerVariablesManager();
        switch (mode) {
            case "set":
                manager.setServerVariable(var, val);
                break;
            case "add":
                manager.addServerVariable(var, val);
                break;
            case "remove":
                manager.removeServerVariable(var, val);
                break;
            case "reset":
                manager.resetServerVariable(var);
                break;
        }
    }
}