package de.kesuaheli.twitchchatbridge.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import de.kesuaheli.twitchchatbridge.config.Config;
import de.kesuaheli.twitchchatbridge.integrations.IPlatformBot;
import de.kesuaheli.twitchchatbridge.integrations.Platform;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import org.apache.commons.lang3.StringUtils;

import static de.kesuaheli.twitchchatbridge.TwitchChatMod.CONFIG;

public class PlatformScopedCommand extends LiteralArgumentBuilder<FabricClientCommandSource> {
  public final Platform platform;

  public PlatformScopedCommand(String name, Platform platform) {
    super(name);
    this.platform = platform;
  }

  public IPlatformBot getBot() {
    return switch (this.platform) {
      case TWITCH -> TwitchChatMod.twitch_bot;
      case YOUTUBE -> TwitchChatMod.youtube_bot;
      case null -> null;
      default -> throw new IllegalArgumentException("Unknown platform");
    };
  }

  public <T> T getConfigValue(String name, Class<T> type) {
    name = this.platform.toString() + StringUtils.capitalize(name);

    Object value;
    try {
      value = Config.class.getField(name).get(CONFIG);
    } catch (NoSuchFieldException | IllegalAccessException e) {
      throw new RuntimeException(e);
    }

    return type.cast(value);
  }

  public <T> void setConfigValue(String name, T value) {
    name = this.platform.toString() + StringUtils.capitalize(name);

    try {
      Config.class.getField(name).set(CONFIG, value);
    } catch (NoSuchFieldException | IllegalAccessException e) {
      throw new RuntimeException(e);
    }
  }
}
