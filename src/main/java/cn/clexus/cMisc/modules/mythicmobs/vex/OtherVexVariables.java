package cn.clexus.cMisc.modules.mythicmobs.vex;

import cn.clexus.cMisc.CMisc;
import cn.drcomo.model.VariableResult;
import io.lumine.mythic.core.skills.placeholders.types.GeneralPlaceholder;
import org.bukkit.Bukkit;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class OtherVexVariables implements GeneralPlaceholder {
    @Override
    public String apply(String string) {
        String[] parts = string.split("\\.");
        if (parts.length != 2) {
            return "Invalid format, expected other.vex.playerName.variableID";
        }
        var pName = parts[0];
        var varID = parts[1];
        var player = Bukkit.getPlayerExact(pName);
        if (player == null) {
            return "Player not found: " + pName;
        }
        CompletableFuture<VariableResult> result = CMisc.playerVariablesManager.getPlayerVariable(player, varID);
        try {
            return result.get().getValue();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }
}
