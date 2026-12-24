package de.kesuaheli.twitchchatbridge.integrations.twitch;

import com.github.philippheuer.credentialmanager.domain.OAuth2Credential;
import com.github.philippheuer.events4j.core.EventManager;
import com.github.twitch4j.TwitchClient;
import com.github.twitch4j.TwitchClientBuilder;
import com.github.twitch4j.auth.providers.TwitchIdentityProvider;
import com.github.twitch4j.chat.events.channel.*;
import com.github.twitch4j.helix.domain.User;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.badge.Badge;
import de.kesuaheli.twitchchatbridge.badge.BadgeFont;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.List;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.USERNAME_COLOR_CACHE;

public class TwitchBot implements IPlatformBot {
  public static List<String> REQUIRED_SCOPES = List.of("chat:read", "chat:edit");

  private TwitchClient twitchClient;
  private final TwitchClientBuilder twitchClientBuilder;
  private String username;
  private List<Badge> userBadges;
  private Map<String, String> pendingBadges;
  private final String oauthKey;
  private String channel;
  private String channelID;
  private final ExecutorService myExecutor;
  private boolean isConnected;

  public TwitchBot(String oauthKey, String channel) {
    this.channel = channel.toLowerCase();
    this.oauthKey = oauthKey.replaceFirst("^oauth:", "");

    OAuth2Credential credential = new OAuth2Credential("twitch", oauthKey);
    twitchClientBuilder = TwitchClientBuilder.builder()
        .withChatAccount(credential)
        .withEnableChat(true)
        .withEnableHelix(true)
        ;

    this.myExecutor = Executors.newCachedThreadPool();
  }

  private boolean checkToken() {
    Optional<OAuth2Credential> credentialInformation = new TwitchIdentityProvider(null, null, null)
            .getAdditionalCredentialInformation(twitchClientBuilder.getChatAccount());
    if (credentialInformation.isEmpty()) {
      return false;
    }
    HashSet<String> tokenScopes = new HashSet<>(credentialInformation.get().getScopes());
    return tokenScopes.containsAll(REQUIRED_SCOPES);
  }

  public void start() {
    myExecutor.execute(() -> {
      if (!this.checkToken()) {
        if (Minecraft.getInstance().player == null) {
          TwitchChatMod.LOGGER.error("Failed to start twitch connection: invalid or unsufficient token given, need at least the scopes '{}'", REQUIRED_SCOPES);
        } else {
          TwitchChatMod.addChatErrorMessage("text.twitchchat.chat.invalid_token",
            Component.translatable("text.twitchchat.chat.invalid_token.scope_hint", REQUIRED_SCOPES)
          );
        }
        return;
      }

      isConnected = true;
      twitchClient = twitchClientBuilder.build();
      EventManager eventManager = twitchClient.getEventManager();
      eventManager.onEvent(ChannelMessageEvent.class, this::onMessage);
      eventManager.onEvent(GlobalUserStateEvent.class, this::onConnect);
      eventManager.onEvent(ChannelNoticeEvent.class, this::onNotice);
      eventManager.onEvent(ChannelLeaveEvent.class, this::onDisconnect);
      eventManager.onEvent(ChannelMessageActionEvent.class, this::onAction);
      eventManager.onEvent(UserStateEvent.class, this::onUserstate);
      eventManager.onEvent(ChannelJoinEvent.class, this::onChannelJoin);

      if (!Objects.equals(this.channel, "")) {
        joinChannel(channel);
      }
    });
  }

  public void stop() {
    isConnected = false;
    twitchClient.close();
    myExecutor.shutdown();
  }

  public void shutdown() {
    this.stop();
  }

  public boolean isConnected() {
    return isConnected;
  }

  public void onMessage(ChannelMessageEvent event) {
    if (!TwitchChatMod.CONFIG.printMessagesInChat) return;
    FormatMessage.formatAndSend(event, false);
  }

  public void onConnect(GlobalUserStateEvent event) {
    this.username = event.getDisplayName().orElse(event.getMessageEvent().getUserName());
    this.userBadges = new ArrayList<>();
    event.getMessageEvent().getBadges().forEach((name,  version) -> {
      try {
        Badge badge = TwitchChatMod.BADGES.get(name, version);
        this.userBadges.add(badge);
      } catch (IllegalArgumentException ignored) {}
    });

    String colorTag = event.getColor().orElse(null);
    if (colorTag != null) {
      Color userColor = Color.decode(colorTag);
      TextColor formattingColor = TextColor.fromRgb(userColor.getRGB());

      USERNAME_COLOR_CACHE.putUsernameColor(getUsername(), formattingColor);
    }
  }

  public void onNotice(ChannelNoticeEvent event) {
    System.out.println("TWITCH NOTICE: " + event.toString());
    TwitchChatMod.addChatNotification(Component.literal(event.getMessage()));
  }


  public void onDisconnect(ChannelLeaveEvent event) {
    System.out.println("TWITCH DISCONNECT: " + event.toString());
  }

  // Handle /me
  public void onAction(ChannelMessageActionEvent event) {
    if (!TwitchChatMod.CONFIG.printMessagesInChat) return;
    FormatMessage.formatAndSend(event, true);
  }

  public void onUserstate(UserStateEvent event) {
    this.pendingBadges = event.getMessageEvent().getBadges();
  }

  public void onChannelJoin(ChannelJoinEvent event) {
    if (event.getUser().getName().equalsIgnoreCase(this.username)) {
      this.onChannelJoinMe(event);
    }
  }

  private void onChannelJoinMe(ChannelJoinEvent event) {
    String ID = getUserID(event.getChannel().getName());
    String channelName = event.getChannel().getName();
    if (Objects.equals(this.channelID, ID) || !Objects.equals(channelName, this.channel)) return;
    this.channelID = ID;
    TwitchChatMod.addChatNotification(Component.translatable("text.twitchchat.bot.connected", channelName));
  }

  public void sendMessage(String message) {
    twitchClient.getChat().sendMessage(this.channel, message);
  }

  public String getUsername() {
    return username;
  }
  public List<Badge> getUserBadges() {
    return this.userBadges;
  }

  public String getChannelID() {
    return this.channelID;
  }

  public String getUserID() {
    return getUserID(null);
  }
  public String getUserID(String username) {
    if (username == null) username = this.username;

    return twitchClient.getHelix()
        .getUsers(this.oauthKey, null, List.of(username)).execute()
        .getUsers().getFirst()
        .getId();
  }

  public @Nullable User getUserByID(@NotNull String userID) {
    try {
      return twitchClient.getHelix()
        .getUsers(this.oauthKey, List.of(userID), null).execute()
        .getUsers().getFirst();
    } catch (NoSuchElementException e) {
      TwitchChatMod.LOGGER.warn("Failed to get twitch user for ID " + userID + ": " + e.getMessage());
      return null;
    }
  }

  public void joinChannel(String channel) {
    if (!this.isConnected()) return;
    String oldChannel = this.channel;
    this.channel = channel.toLowerCase();

    myExecutor.execute(() -> {
      if (oldChannel != null && !Objects.equals(this.channel, oldChannel) && twitchClient.getChat().isChannelJoined(oldChannel)) {
        twitchClient.getChat().leaveChannel(oldChannel); // Leave the channel
      }
      if (!twitchClient.getChat().isChannelJoined(this.channel)) {
        twitchClient.getChat().joinChannel(this.channel); // Join the new channel
      }

      String channelID = getUserID(channel);
      twitchClient.getHelix().getGlobalChatBadges(this.oauthKey).execute().getBadgeSets().forEach(TwitchChatMod.BADGES::add);
      twitchClient.getHelix().getChannelChatBadges(this.oauthKey, channelID).execute().getBadgeSets().forEach(chatBadgeSet -> TwitchChatMod.BADGES.add(channelID, chatBadgeSet));
      BadgeFont.reload();

      handlePendingBadges();
    });
  }

  private void handlePendingBadges() {
    if (this.pendingBadges == null ) return;

    this.userBadges = new ArrayList<>();
    final boolean[] isFounder = {false};
    this.pendingBadges.forEach((name, version) -> {
      if (isFounder[0] && name.equals("subscriber")) {
        return;
      } else if (name.equals("founder")) {
        isFounder[0] = true;
        this.userBadges.removeIf(b -> b.getName().equals("subscriber"));
      }
      try {
        Badge badge = TwitchChatMod.BADGES.get(this.channelID, name, version);
        this.userBadges.add(badge);
      } catch (IllegalArgumentException ignored) {}
    });
    this.pendingBadges = null;
  }
}
