package cn.clexus.cMisc.modules;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.entity.Player;

public class RespawnCommand {
    public static LiteralArgumentBuilder<CommandSourceStack> getCommand() {
        return Commands.literal("respawn")
                .then(Commands.argument("玩家", ArgumentTypes.player())
                        .executes(ctx->{
                            final PlayerSelectorArgumentResolver targetResolver = ctx.getArgument("玩家", PlayerSelectorArgumentResolver.class);
                            final Player target = targetResolver.resolve(ctx.getSource()).getFirst();
                            target.spigot().respawn();
                            return 1;
                        })
                );
    }
}
