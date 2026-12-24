package de.kesuaheli.twitchchatbridge.mixin;

import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.integrations.twitch.FormatMessage;
import de.kesuaheli.twitchchatbridge.integrations.twitch.TwitchBot;
import de.kesuaheli.twitchchatbridge.integrations.youtube.YoutubeBot;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.regex.Pattern;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.CONFIG;

@Mixin(ChatScreen.class)
public class ChatMixin {
  @Inject(at = @At("HEAD"), method = "handleChatInput", cancellable = true)
  private void handleChatInput(String message, boolean addToRecent, CallbackInfo info) {
    // TODO: This disables any vanilla command (/msg, /w, /me, ect) and other mods.
    //  Why not allow all messages starting with `/` ? This does allow you to run twitch commands, but at the cost of minecraft ones.
    //  How about making it a config instead ? So people could choose if they want to forward commands to twitch, or just messages
    boolean is_mod_command = message.startsWith("/" + CONFIG.command + " ");
    boolean global_prefix = message.startsWith(CONFIG.prefix) &&
        // Allow users to write /twitch commands (such as disabling and enabling the mod) when their prefix is "".
        !(CONFIG.prefix.isEmpty() && is_mod_command);
    boolean twitch_prefix = !CONFIG.twitchSendPrefix.isEmpty() && message.startsWith(CONFIG.twitchSendPrefix);
    boolean youtube_prefix = !CONFIG.youtubeSendPrefix.isEmpty() && message.startsWith(CONFIG.youtubeSendPrefix);

    if (!global_prefix && !twitch_prefix && !youtube_prefix) {
      return;
    }

    // from now on we know the message is supposed to be a twitch message, so cancel the normal sendMessage method
    info.cancel();
    message = message.replaceFirst("^"+ Pattern.quote(CONFIG.prefix), "");

    if (global_prefix || twitch_prefix) {
      forwardToTwitch(message);
    }

    // TODO: For this to work, we need the user's token
    // if (global_prefix || youtube_prefix) {
    //  forwardToYoutube(message);
    // }
  }

  @Unique
  private void forwardToYoutube(String message) {
    YoutubeBot bot = TwitchChatMod.youtube_bot;

    if (bot == null || !bot.isConnected()) {
      TwitchChatMod.addChatNotification(Component.translatable("text.twitchchat.chat.youtube_integration_disabled"));
      return;
    }

    bot.sendMessage(message); // Send the message to the YouTube Chat
  }

  @Unique
  private void forwardToTwitch(String message) {
    TwitchBot bot = TwitchChatMod.twitch_bot;

    if (bot == null || !bot.isConnected()) {
      TwitchChatMod.addChatNotification(Component.translatable("text.twitchchat.chat.twitch_integration_disabled"));
      return;
    }

    bot.sendMessage(message); // Send the message to the twitch IRC Chat

    final String ACTION_MESSAGE_PREFIX = "/me ";
    boolean isActionMessage = message.startsWith(ACTION_MESSAGE_PREFIX);
    if (isActionMessage) message = message.replaceFirst("^"+ACTION_MESSAGE_PREFIX, "");

    FormatMessage.formatAndSend(message, isActionMessage);
  }
}
