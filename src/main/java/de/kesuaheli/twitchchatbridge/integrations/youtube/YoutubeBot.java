package de.kesuaheli.twitchchatbridge.integrations.youtube;

import com.github.kusaanko.youtubelivechat.ChatItem;
import com.github.kusaanko.youtubelivechat.IdType;
import com.github.kusaanko.youtubelivechat.YouTubeLiveChat;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import de.kesuaheli.twitchchatbridge.integrations.twitch.FormatMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.LOGGER;

public class YoutubeBot implements IPlatformBot {
  // TODO: Is that often enough or do we want faster polling ?
  private static final TimeUnitValue POLLING_INTERVAL = new TimeUnitValue(200, TimeUnit.MILLISECONDS);
  // Defines a max amount of retries equivalent to 10s
  private static final long MAX_RETRIES = POLLING_INTERVAL.unit().convert(10, TimeUnit.SECONDS) / POLLING_INTERVAL.value;

  private YouTubeLiveChat live_chat;
  private ScheduledExecutorService executor;
  private ScheduledFuture<?> pollTask;

  private ChannelIdentifier channel_id;
  private long error_count;

  private boolean connected = false;

  // TODO: Setting for TOP_CHAT_ONLY
  public YoutubeBot(String channelNameOrId) {
    this.executor = Executors.newSingleThreadScheduledExecutor();
    this.channel_id = ChannelIdentifier.fromChannelNameOrId(channelNameOrId);
  }

  private void connect(ChannelIdentifier channel_id) {
    try {
      // Annoyingly, it looks like if streamer has 2 feeds, 1 horizontal, 1 vertical, this lib will only detect the first one (usually vertical)
      // TODO: Support for VideoID -> Would allow user to override which feed to use if multiple.
      //  Caveat -> VideoID changes for every stream, so good candidate for a "/youtube watch" command, but not for Config setting
      this.live_chat = new YouTubeLiveChat(channel_id.channel, true, channel_id.idType);
      this.channel_id = channel_id; // Connect was successful, save the currently connected channel details
      this.connected = true;
      this.error_count = 0;

      TwitchChatMod.addChatNotification(Component.translatable("text.twitchchat.bot.connected", channel_id.channel));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  private boolean tryConnect(ChannelIdentifier channel_id) {
    try {
      connect(channel_id);
      return true;
    } catch (RuntimeException e) {
      // Retry once with the other type
      if (channel_id.idType == IdType.CHANNEL) {
        channel_id = new ChannelIdentifier(IdType.USER, channel_id.channel);
      } else {
        channel_id = new ChannelIdentifier(IdType.CHANNEL, channel_id.channel);
      }
      try {
        connect(channel_id);
        return true;
      } catch (RuntimeException _) {
        return false;
      }
    }
  }

  public boolean isConnected() {
    return connected;
  }

  public void sendMessage(String message) {
    try {
      // TODO: Not gonna work, need to figure out OAuth
      this.live_chat.sendMessage(message);
    } catch (IOException | IllegalStateException e) {
      TwitchChatMod.addErrorMessage(Component.translatable("text.twitchchat.chat.youtube.message_send_failed", e.getMessage()));
    }
  }

  public void joinChannel(String channelNameOrId) {
    this.joinChannel(ChannelIdentifier.fromChannelNameOrId(channelNameOrId));
  }

  private void joinChannel(ChannelIdentifier channel_id) {
    executor.execute(() -> {
      this.channel_id = channel_id;
      this.live_chat = null; // force disconnection

      if (!tryConnect(channel_id)) {
        // Send an error message once, but main poll loop will keep trying until channel goes live
        TwitchChatMod.addErrorMessage(Component.translatable("text.twitchchat.chat.youtube.connection_failed", channel_id.channel));
      }
    });
  }

  public void start() {
    this.stop();

    executor.execute(() -> {
      this.live_chat = null;

      pollTask = executor.scheduleWithFixedDelay(this::poll, 0, POLLING_INTERVAL.value, POLLING_INTERVAL.unit);
    });
  }

  public void stop() {
    if (pollTask != null) {
      pollTask.cancel(true);
    }
    // Ensures we set the connected flag to false AFTER the task has fully terminated by submitting a new one in the queue
    executor.execute(() -> {
      connected = false;
    });
  }

  public void shutdown() {
    this.stop();
    executor.shutdown();
  }

  private void poll() {
    if (this.live_chat == null) {
      if (!tryConnect(channel_id)) {
        return; // Failed to connect, will retry on next poll loop
      }
    }

    try {
      live_chat.update();
      error_count = 0; // Reset count on success: Only abort if we get 10s in a row without a successful update
    } catch (IOException e) {
      error_count++;
      if (error_count > MAX_RETRIES) {
        Throwable cause = e.getCause();
        String message = cause != null ? cause.getMessage() : e.getMessage();
        TwitchChatMod.addErrorMessage(Component.translatable("text.twitchchat.chat.youtube.polling_failed", message));
        this.stop();
        return;
      }
    }
    if (!TwitchChatMod.CONFIG.printMessagesInChat) return;

    for (ChatItem item : live_chat.getChatItems()) {
      if (Minecraft.getInstance().player == null) {
        LOGGER.info("{}: {}", item.getAuthorName(), item.getMessage());
      } else {
        FormatMessage.formatAndSend(item, false);
      }
    }
  }

  public record TimeUnitValue(long value, TimeUnit unit) {}

  // Allows user to use "@ChannelName" or "ChannelName" or "UCabc123ABC[...]" and try to guess the right type of ID
  private record ChannelIdentifier(IdType idType, String channel) {
    public static ChannelIdentifier fromChannelNameOrId(String channelNameOrId) {
      IdType type;

      if (channelNameOrId.startsWith("@")) {
        type = IdType.USER;
        channelNameOrId = channelNameOrId.substring(1);
      } else if (channelNameOrId.length() == 24 && channelNameOrId.startsWith("UC")) {
        type = IdType.CHANNEL;
      } else {
        type = IdType.USER;
      }
      return new ChannelIdentifier(type, channelNameOrId);
    }
  }
}
