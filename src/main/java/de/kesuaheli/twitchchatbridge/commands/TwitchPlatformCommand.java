package de.kesuaheli.twitchchatbridge.commands;

import de.kesuaheli.twitchchatbridge.integrations.Platform;

public class TwitchPlatformCommand extends PlatformScopedCommand {
  public TwitchPlatformCommand(Platform platform) {
    super(platform.toString(), platform);
    then(new TwitchEnableCommand(platform));
    then(new TwitchDisableCommand(platform));
    then(new TwitchWatchCommand(platform));
  }
}
