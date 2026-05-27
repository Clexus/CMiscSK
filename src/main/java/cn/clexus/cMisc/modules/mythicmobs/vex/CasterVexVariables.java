package cn.clexus.cMisc.modules.mythicmobs.vex;

import cn.clexus.cMisc.CMisc;
import cn.drcomo.model.VariableResult;
import io.lumine.mythic.core.skills.placeholders.PlaceholderMeta;
import io.lumine.mythic.core.skills.placeholders.types.MetaPlaceholder;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class CasterVexVariables implements MetaPlaceholder {
    @Override
    public String apply(PlaceholderMeta placeholderMeta, String string) {
        if(!placeholderMeta.getCaster().getEntity().isPlayer()) return "NotPlayer";
        Player player = (Player) placeholderMeta.getCaster().getEntity().getBukkitEntity();
        CompletableFuture<VariableResult> result = CMisc.playerVariablesManager.getPlayerVariable(player, string);
        try {
            return result.get().getValue();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }
}
