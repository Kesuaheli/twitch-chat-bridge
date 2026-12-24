package de.kesuaheli.twitchchatbridge.config;

import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.controller.ControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.ConfigField;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.autogen.*;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.quiltmc.parsers.json.JsonReader;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.CONFIG;

public class Config {
  private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("twitchchatbridge/config.json5");

  static final ConfigClassHandler<Config> HANDLER = ConfigClassHandler.createBuilder(Config.class)
      .id(Identifier.fromNamespaceAndPath("twitchchat", "config"))
      .serializer(config -> GsonConfigSerializerBuilder.create(config)
          .setPath(PATH)
          .setJson5(true)
          .build())
      .build();

  // -----------------
  // ---- General ----
  // -----------------

  @SerialEntry(comment = "Whether to automatically enable the connection to Twitch & YouTube when Minecraft starts")
  @AutoGen(category = "general")
  @TickBox
  public boolean autoConnect = true;

  // @PredicateConstraint("prefixConstraintFunction")
  @SerialEntry(comment = "The chat prefix to send a message to all platforms")
  @AutoGen(category = "general")
  @StringField
  public String prefix = ":";

  // @RestartRequired
  // @RegexConstraint("[a-z][a-z0-9]*")
  @SerialEntry(comment = "The name to use for the command (Default \"twitch\" means \"/twitch\")")
  @AutoGen(category = "general")
  @StringField
  public String command = "stream-bridge";

  @SerialEntry(comment = "A list of usernames to ignore messages form i.e. their messages don't show up in-game")
  @AutoGen(category = "general")
  @ListGroup(controllerFactory = CopyStringFieldImpl.class, valueFactory = CopyStringFieldImpl.class)
  public List<String> ignoreList = new ArrayList<>();

  @SerialEntry(comment = "Whether to only send messages and disable receiving messages from platforms")
  @AutoGen(category = "general", group = "behaviour")
  @TickBox
  public boolean printMessagesInChat = true;

  @SerialEntry(comment = "Whether the platforms chat messages should be broadcast to the entire server")
  @AutoGen(category = "general", group = "behaviour")
  @TickBox
  public boolean broadcast = false;

  @SerialEntry(comment = "Whether to use tab completion for the \"/twitch watch <channel>\" command")
  @AutoGen(category = "general", group = "cosmetics")
  @TickBox
  public boolean twitchWatchSuggestions = false; // TODO: Rename to commandWatchSuggestions ?

  @SerialEntry(comment = "How chat messages timestamp should be formatted (Default \"[H:mm]\")")
  @AutoGen(category = "general", group = "cosmetics")
  @StringField
  public String dateFormat = "[H:mm]";

  @SerialEntry(comment = "Whether to show the users pronouns inline or only when hovering their username")
  @AutoGen(category = "general", group = "cosmetics")
  @TickBox
  public boolean showPronounsInline = true;

  @SerialEntry(comment = "Whether to always show the channels user avatar as badge")
  @AutoGen(category = "general", group = "cosmetics")
  @TickBox
  public boolean avatarBadge = false;

  // -----------------
  // --- Platform  ---
  // -----------------

  // @RegexConstraint("^\\w{4,25}|$")
  @SerialEntry(comment = "The Twitch channel name to fetch chat messages from")
  @AutoGen(category = "platforms", group = "twitch")
  @StringField
  public String twitchChannel = "";

  // @PredicateConstraint("prefixConstraintFunction")
  @SerialEntry(comment = "The chat prefix to send a message to Twitch specifically")
  // TODO: Temporarily disabled until we figure out YouTube sendMessage
  // @AutoGen(category = "platforms", group = "twitch")
  @StringField
  public String twitchSendPrefix = "";

  @SerialEntry(comment = "The prefix to write before Twitch chat messages")
  @AutoGen(category = "platforms", group = "twitch")
  @StringField
  public String twitchBroadcastPrefix = "[Twitch] ";

  @SuppressWarnings("DataFlowIssue")
  @SerialEntry(comment = "The prefix to write before Twitch chat messages")
  @AutoGen(category = "platforms", group = "twitch")
  @ColorField
  public Color twitchBroadcastPrefixColor = new Color(TextColor.DARK_PURPLE.getValue());

  // @RegexConstraint("^@?\\w{1,60}|$")
  @SerialEntry(comment = "The YouTube channel (name or ID) to fetch chat messages from")
  @AutoGen(category = "platforms", group = "youtube")
  @StringField
  public String youtubeChannel = "";

  // @PredicateConstraint("prefixConstraintFunction")
  @SerialEntry(comment = "The chat prefix to send a message to YouTube specifically")
  // TODO: Temporarily disabled until we figure out YouTube sendMessage
  // @AutoGen(category = "platforms", group = "youtube")
  @StringField
  public String youtubeSendPrefix = "";

  @SerialEntry(comment = "The prefix to write before YouTube chat messages")
  @AutoGen(category = "platforms", group = "youtube")
  @StringField
  public String youtubeBroadcastPrefix = "[YouTube] ";

  @SuppressWarnings("DataFlowIssue")
  @SerialEntry(comment = "The prefix to write before YouTube chat messages")
  @AutoGen(category = "platforms", group = "youtube")
  @ColorField
  public Color youtubeBroadcastPrefixColor = new Color(TextColor.DARK_RED.getValue());

  // -----------------
  // -- Credentials --
  // -----------------

  @SerialEntry(comment = """
    Your twitch account oauth token
    1. Don't show this anywhere! It's basically an access to your account
    2. Generate one on https://twitchtokengenerator.com
  """)
  @AutoGen(category = "credentials")
  @StringField
  public String twitchOauthKey = "";

  // -----------------
  // -- Deprecated  --
  // -----------------

  @SerialEntry(comment = """
    [DEPRECATED] Your twitch account oauth token
    1. Don't show this anywhere! It's basically an access to your account
    2. Generate one on https://twitchtokengenerator.com
  """)
  @StringField
  @Deprecated
  public String oauthKey = "";

  // @RegexConstraint("^\\w{4,25}|$")
  @SerialEntry(comment = "[DEPRECATED] The channel name currently joined")
  @StringField
  @Deprecated
  public String channel = "";

  @SerialEntry(comment = "[DEPRECATED] The prefix to write before twitch chat messages")
  @StringField
  @Deprecated
  public String broadcastPrefix = "[twitch] ";

  public static void save() {
    HANDLER.save();
    TwitchChatMod.LOGGER.info("config saved!");
  }

  public static void load() {
    String oldConfigString;
    try {
      oldConfigString = Files.readString(PATH);
    } catch (IOException ignored) {
      oldConfigString = "";
    }

    HANDLER.load();
    CONFIG = HANDLER.instance();

    if (oldConfigString.isBlank()) return;

    try {
      if (CONFIG.migrateLegacy(oldConfigString)) save();
    } catch (IOException ignored) {
    }
  }

  public static Config instance() {
    return HANDLER.instance();
  }

  public boolean missingYoutubeConfig() {
    return this.youtubeChannel.isEmpty();
  }

  public boolean missingTwitchConfig() {
      return this.twitchChannel.isEmpty() || this.twitchOauthKey.isEmpty();
  }

  public boolean noPlatformConfigured() {
      return missingTwitchConfig() && missingYoutubeConfig();
  }

  private boolean migrateLegacy(String oldConfig) throws IOException {
    final JsonReader jsonReader = JsonReader.json5(oldConfig);
    try {
      return migrateLegacy(jsonReader);
    } catch (IOException e) {
      jsonReader.close();
      throw e;
    }
  }

  private boolean migrateLegacy(JsonReader jsonReader) throws IOException {
    boolean changedAny = false;
    jsonReader.beginObject();
    while (jsonReader.hasNext()) {
      final String jsonKey = jsonReader.nextName();
      if (this.twitchOauthKey.equals(HANDLER.defaults().twitchOauthKey) && jsonKey.equals("credentials")) {
        changedAny |= this.migrateCredentials(jsonReader);
        continue;
      }
      jsonReader.skipValue();
    }
    jsonReader.close();
    return changedAny;
  }

  private boolean migrateCredentials(JsonReader jsonReader) throws IOException {
    boolean changedAny = false;
    jsonReader.beginObject();
    while (jsonReader.hasNext()) {
      final String jsonKey = jsonReader.nextName();
      if (!jsonKey.equals("oauthKey")) {
        jsonReader.skipValue();
        continue;
      }
      String jsonVal = jsonReader.nextString();
      if (jsonVal.equals(HANDLER.defaults().twitchOauthKey)) continue;
      this.twitchOauthKey = jsonVal;
      changedAny = true;
    }
    return changedAny;
  }

  public static class CopyStringFieldImpl implements ListGroup.ControllerFactory<String>, ListGroup.ValueFactory<String> {
    @Override
    public ControllerBuilder<String> createController(ListGroup annotation, ConfigField<List<String>> field, OptionAccess storage, Option<String> option) {
      return StringControllerBuilder.create(option);
    }

    @Override
    public String provideNewValue() {
      return "";
    }
  }
}
