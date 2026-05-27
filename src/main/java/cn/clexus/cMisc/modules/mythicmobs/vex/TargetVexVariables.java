package cn.clexus.cMisc.modules.mythicmobs.vex;

import cn.clexus.cMisc.CMisc;
import cn.drcomo.model.VariableResult;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.core.skills.placeholders.types.EntityPlaceholder;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class TargetVexVariables implements EntityPlaceholder {
    @Override
    public String apply(AbstractEntity entity, String string) {
        if(!entity.isPlayer()) return "NotPlayer";
        Player player = (Player) entity.getBukkitEntity();
        CompletableFuture<VariableResult> result = CMisc.playerVariablesManager.getPlayerVariable(player, string);
        try {
            return result.get().getValue();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }
}
