package de.kesuaheli.twitchchatbridge.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import de.kesuaheli.twitchchatbridge.integrations.Platform;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class TwitchDisableCommand extends LiteralArgumentBuilder<FabricClientCommandSource> {
  TwitchDisableCommand(Platform platform) {
    super("disable", platform);
    executes(this::execute);
  }

  private int execute(CommandContext<FabricClientCommandSource> ctx) {
    if (this.platform == null) {
      int success = 0;

      if (TwitchChatMod.tryStopTwitch()) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.disable.disabled", Platform.TWITCH.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        success++;
      }
      if (TwitchChatMod.tryStopYoutube()) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.disable.disabled", Platform.YOUTUBE.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        success++;
      }
      if (success == 0) {
        ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.disable.all_already_disabled"));
      }
      return success;
    }

    IPlatformBot bot = getBot();

    if (bot == null || !bot.isConnected()) {
      ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.disable.already_disabled", this.platform.displayName()));
      return 0;
    }

    bot.stop();
    ctx.getSource().sendFeedback(Component.translatable("text.twitchchat.command.disable.disabled", this.platform.displayName()).withStyle(ChatFormatting.DARK_GRAY));
    return 1;
  }
}
