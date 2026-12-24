package de.kesuaheli.twitchchatbridge.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import de.kesuaheli.twitchchatbridge.config.Config;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import de.kesuaheli.twitchchatbridge.integrations.Platform;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.Objects;


public class TwitchWatchCommand extends LiteralArgumentBuilder<FabricClientCommandSource> {
  TwitchWatchCommand(Platform platform) {
    super("watch", platform);
    executes(this::executeGet);
    then(ClientCommands.argument("channel_name", StringArgumentType.string())
      .suggests(new TwitchWatchSuggestionProvider())
      .executes(this::execute)
    );
  }

  private int executeGet(CommandContext<FabricClientCommandSource> ctx) {
    String channel = getConfigValue("channel", String.class);

    if (Objects.equals(channel, "")) {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.watch.no_channel"));
    } else {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.watch", channel));
    }
    return 1;
  }

  private int execute(CommandContext<FabricClientCommandSource> ctx) {
    String channel = StringArgumentType.getString(ctx, "channel_name");
    IPlatformBot bot = getBot();

    setConfigValue("channel", channel);
    // Also switch channels if the bot has been initialized
    if (bot != null) {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.watch.switching", channel));
      // TODO: Support for Video type ID for YouTube
      bot.joinChannel(channel);
    } else {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.watch.connect_on_enable", channel));
    }
    Config.save();
    return 1;
  }
}
