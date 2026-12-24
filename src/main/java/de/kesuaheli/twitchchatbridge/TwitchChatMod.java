package de.kesuaheli.twitchchatbridge;

import com.google.common.base.Strings;
import com.mojang.blaze3d.systems.RenderSystem;
import de.kesuaheli.twitchchatbridge.badge.BadgeSet;
import de.kesuaheli.twitchchatbridge.commands.TwitchBaseCommand;
import de.kesuaheli.twitchchatbridge.config.Config;
import de.kesuaheli.twitchchatbridge.integrations.twitch.TwitchBot;
import de.kesuaheli.twitchchatbridge.integrations.youtube.YoutubeBot;
import de.kesuaheli.twitchchatbridge.util.Constants;
import de.kesuaheli.twitchchatbridge.util.UsernameColorCache;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.packs.PackType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TwitchChatMod implements ModInitializer {
  public final static Logger LOGGER = LoggerFactory.getLogger(TwitchChatMod.class);
  public static final String VERSION = FabricLoader.getInstance().getModContainer("twitchchatbridge").orElseThrow().getMetadata().getVersion().getFriendlyString();
  public static Config CONFIG = Config.instance();
  public static TwitchBot twitch_bot;
  public static YoutubeBot youtube_bot;
  public static final BadgeSet BADGES = new BadgeSet();
  public static final UsernameColorCache USERNAME_COLOR_CACHE = new UsernameColorCache();

  @Override
  public void onInitialize() {
    Config.load();

    // Migrate old twitch-only config
    if (!Strings.isNullOrEmpty(CONFIG.channel)) {
      if (Strings.isNullOrEmpty(CONFIG.twitchChannel)) {
        CONFIG.twitchBroadcastPrefix = CONFIG.broadcastPrefix;
        CONFIG.twitchChannel = CONFIG.channel;
        CONFIG.twitchOauthKey = CONFIG.oauthKey;
      }
      CONFIG.channel = "";
      CONFIG.broadcastPrefix = "";
      CONFIG.oauthKey = "";
      Config.save();
    }

    // Register commands
    ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
      dispatcher.register(new TwitchBaseCommand(CONFIG.command)));

    // Register reload listener
    ResourceLoader.get(PackType.CLIENT_RESOURCES)
        .registerReloadListener(Constants.id("reload"), new TwitchChatResourceReloadListener());

    // TODO: Does it makes sense that this triggers before we join a world ? There is no Chat on the Main Menu
    //  If we want to keep it for faster "boot time" we need to ensure we shutdown it on Game Quit (not world quit, actual Game Quit) :
    //  Game currently takes 30s to actually stop the running process and results in a Watchdog Crash, I'm assuming that's because of the Executor still running
    if (CONFIG.autoConnect) {
      autoConnect();
    }

    // Bugfix for the shutdown issue mentioned above: When game is closing, shutdown the executors
    ClientLifecycleEvents.CLIENT_STOPPING.register(TwitchChatMod::onClientShutdown);
  }

  private static void onClientShutdown(Minecraft client) {
    if (twitch_bot != null) {
      twitch_bot.shutdown();
    }

    if (youtube_bot != null) {
      youtube_bot.shutdown();
    }
  }

  private static void autoConnect() {
    if (CONFIG.noPlatformConfigured()) {
      LOGGER.info("Auto-Connect enabled, but no channel or oauth key set. Please set up your config and enable the bot manually by running \"/{} enable\".", CONFIG.command);
      return;
    }

    LOGGER.info("Auto-Connect enabled. Starting bot...");

    tryStartTwitch();
    tryStartYoutube();
  }

  public static boolean tryStartTwitch() {
    if (CONFIG.missingTwitchConfig()) {
      return false;
    }
    if (twitch_bot != null && twitch_bot.isConnected()) {
      return false;
    } else {
      twitch_bot = new TwitchBot(CONFIG.twitchOauthKey, CONFIG.twitchChannel);
    }
    twitch_bot.start();
    return true;
  }

  public static boolean tryStartYoutube() {
    if (CONFIG.missingYoutubeConfig()) {
      return false;
    }
    if (youtube_bot != null) {
      if (youtube_bot.isConnected()) {
        return false;
      }
    } else {
      youtube_bot = new YoutubeBot(CONFIG.youtubeChannel);
    }
    youtube_bot.start();
    return true;
  }

  public static boolean tryStopTwitch() {
    if (twitch_bot != null && twitch_bot.isConnected()) {
      twitch_bot.stop();
      return true;
    }
    return false;
  }

  public static boolean tryStopYoutube() {
    if (youtube_bot != null && youtube_bot.isConnected()) {
      youtube_bot.stop();
      return true;
    }
    return false;
  }

  public static void addTwitchMessage(Component message) {
    if (Minecraft.getInstance().player == null) {
      return;
    }

    if (CONFIG.broadcast) {
      Minecraft.getInstance().player.connection.sendChat(message.getString());
      return;
    }

    if (RenderSystem.isOnRenderThread()) {
      Minecraft.getInstance().gui.getChat().addClientSystemMessage(message);
    } else {
      Minecraft.getInstance().executeIfPossible(() -> Minecraft.getInstance().gui.getChat().addClientSystemMessage(message));
    }
  }

  /**
   * Shows a formatted error message in the users chat.
   *
   * @param message the translation key for the message
   * @param details the details
   */
  public static void addChatErrorMessage(String message, MutableComponent details) {
    TwitchChatMod.addChatErrorMessage(Component.translatable(message), details);
  }

  /**
   * Shows a formatted error message in the users chat.
   * Defaults to the mod's LOGGER if chat is not available
   *
   * @param message the translation key for the message
   */
  public static void addErrorMessage(String message) {
    TwitchChatMod.addErrorMessage(message, null);
  }

  /**
   * Shows a formatted error message in the users chat.
   * Defaults to the mod's LOGGER if chat is not available
   *
   * @param message the translation key for the message
   * @param details the details
   */
  public static void addErrorMessage(String message, MutableComponent details) {
    TwitchChatMod.addErrorMessage(Component.translatable(message), details);
  }

  /**
   * Shows a formatted error message in the users chat.
   * Defaults to the mod's LOGGER if chat is not available
   *
   * @param message the message
   * @param details the details
   */
  public static void addErrorMessage(MutableComponent message, @Nullable MutableComponent details) {
    TwitchChatMod.addErrorMessage(TwitchChatMod.formatErrorMessage(message, details));
  }

  /**
     * Shows a formatted error message in the users chat.
     * Defaults to the mod's LOGGER if chat is not available
     *
     * @param message the message
     */
  public static void addErrorMessage(MutableComponent message) {
    if (Minecraft.getInstance().player == null) {
      TwitchChatMod.LOGGER.error(message.getString());
    } else {
      TwitchChatMod.addChatNotification(message);
    }
  }

  /**
   * Shows a formatted error message in the users chat.
   *
   * @param message the message
   * @param details the details
   */
  public static void addChatErrorMessage(MutableComponent message, @Nullable MutableComponent details) {
    TwitchChatMod.addChatNotification(TwitchChatMod.formatErrorMessage(message, details));
  }

  private static MutableComponent formatErrorMessage(MutableComponent message, @Nullable MutableComponent details) {
    message = Component.literal("[ERROR] ")
        .append(message)
        .withStyle(ChatFormatting.RED);
    if (details != null && !details.toString().isEmpty()) {
      message.append(" ").append(details.withStyle(ChatFormatting.RESET));
    }
    return message;
  }

  /**
   * Shows a formatted notification message in the users chat.
   * Defaults to the mod's LOGGER if chat is not available
   *
   * @param message the translation key for the message
   */
  public static void addNotification(MutableComponent message) {
    if (Minecraft.getInstance().player == null) {
      TwitchChatMod.LOGGER.info(message.getString());
    } else {
      TwitchChatMod.addChatNotification(message);
    }
  }

  /**
   * Shows a formatted notification message in the users chat.
   *
   * @param message the translation key for the message
   */
  public static void addChatNotification(MutableComponent message) {
    if (Minecraft.getInstance().player == null) {
      return;
    }

    if (message.getStyle().getColor() == null) {
      message.withStyle(ChatFormatting.DARK_GRAY);
    }

    if (RenderSystem.isOnRenderThread()) {
      Minecraft.getInstance().gui.getChat().addClientSystemMessage(message);
    } else {
      Minecraft.getInstance().executeIfPossible(() -> Minecraft.getInstance().gui.getChat().addClientSystemMessage(message));
    }
  }
}
