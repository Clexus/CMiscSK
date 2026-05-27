package cn.clexus.cMisc.modules.mythicmobs.vex;

import cn.clexus.cMisc.CMisc;
import cn.drcomo.model.VariableResult;
import io.lumine.mythic.core.skills.placeholders.types.GeneralPlaceholder;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class GlobalVexVariables implements GeneralPlaceholder {
    @Override
    public String apply(String string) {
        CompletableFuture<VariableResult> result = CMisc.globalVariablesManager.getServerVariable(string);
        try {
            return result.get().getValue();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }
}
