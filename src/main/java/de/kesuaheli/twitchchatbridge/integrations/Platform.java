package de.kesuaheli.twitchchatbridge.integrations;

public enum Platform {
  TWITCH,
  YOUTUBE;

  @Override
  public String toString() {
    return name().toLowerCase();
  }

  public String displayName() {
    return switch (this) {
      case TWITCH -> "Twitch";
      case YOUTUBE -> "YouTube";
    };
  }
}
