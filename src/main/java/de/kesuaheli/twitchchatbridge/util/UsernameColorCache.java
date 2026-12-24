package de.kesuaheli.twitchchatbridge.util;

import de.kesuaheli.twitchchatbridge.integrations.twitch.CalculateMinecraftColor;
import net.minecraft.network.chat.TextColor;

import java.awt.*;
import java.util.HashMap;

public class UsernameColorCache {
  private final HashMap<String, TextColor> usernameColorCache = new HashMap<>(); // Map of usernames to colors to keep consistency with usernames and colors

  public void putUsernameColor(String nick, TextColor color) {
    if (nick == null || nick.isEmpty() || color == null) return;
    usernameColorCache.put(nick.toLowerCase(), color);
  }
  public void putUsernameColor(String nick, String color) {
    this.putUsernameColor(nick, TextColor.fromRgb(Color.decode(color).getRGB()));
  }
  public void putUsernameColor(String nick) {
    this.putUsernameColor(nick, CalculateMinecraftColor.getDefaultUserColor(nick));
  }

  public TextColor getUsernameColor(String nick) {
    return usernameColorCache.get(nick.toLowerCase());
  }
  public boolean isUsernameColorCached(String nick) {
    return usernameColorCache.containsKey(nick.toLowerCase());
  }
}
