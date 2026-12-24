package de.kesuaheli.twitchchatbridge.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import de.kesuaheli.twitchchatbridge.integrations.Platform;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.CONFIG;

public class TwitchEnableCommand extends LiteralArgumentBuilder<FabricClientCommandSource> {
  TwitchEnableCommand(Platform platform) {
    super("enable", platform);
    executes(this::execute);
  }

  private int execute(CommandContext<FabricClientCommandSource> ctx) {
    IPlatformBot bot = getBot();

    if (bot != null && bot.isConnected()) {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.already_enabled", this.platform.displayName()));
      return 0;
    }

    if (this.platform == Platform.TWITCH) {
      if (CONFIG.twitchOauthKey.isEmpty()) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.set_config"));
        return -1;
      }
    }

    if (this.platform != null) {
      String channel = getConfigValue("channel", String.class);
      if (channel.isEmpty()) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.select_channel", this.platform.toString()));
        return -1;
      }
    } else {
      if (CONFIG.noPlatformConfigured()) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.nothing_configured"));
        return -1;
      }
    }

    int success = 0;
    switch (this.platform) {
      case TWITCH:
        success += TwitchChatMod.tryStartTwitch() ? 1 : 0;
        break;
      case YOUTUBE:
        success += TwitchChatMod.tryStartYoutube() ? 1 : 0;
        break;
      case null:
        success += TwitchChatMod.tryStartTwitch() ? 1 : 0;
        success += TwitchChatMod.tryStartYoutube() ? 1 : 0;
        break;
    }
    if (success == 0) {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.all_already_enabled"));
    } else {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.enable.connecting").withStyle(ChatFormatting.DARK_GRAY));
    }
    return success;
  }
}
