package de.kesuaheli.twitchchatbridge.integrations;

public interface IPlatformBot {
  void joinChannel(String channel);
  boolean isConnected();
  void start();
  void stop();
  void shutdown();
  void sendMessage(String message);
}
