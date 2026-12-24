package de.kesuaheli.twitchchatbridge.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.kesuaheli.twitchchatbridge.integrations.Platform;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

public class TwitchBaseCommand extends LiteralArgumentBuilder<FabricClientCommandSource> {
  public TwitchBaseCommand(String name) {
    super(name);

    for (Platform platform : Platform.values()) {
      then(new TwitchPlatformCommand(platform));
    }
    then(new TwitchEnableCommand(null));
    then(new TwitchDisableCommand(null));
    then(new TwitchBroadcastCommand());
    then(new TwitchConfigCommand());
    executes(ctx -> {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.base.noargs1"));
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.base.noargs2"));
      return 1;
    });
  }
}
