package de.kesuaheli.twitchchatbridge.badge;

import com.github.twitch4j.helix.domain.ChatBadge;
import com.github.twitch4j.helix.domain.User;
import com.mojang.blaze3d.platform.NativeImage;
import de.kesuaheli.twitchchatbridge.TwitchChatMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Badge {
    private final String name;
    private final String version;
    private MutableComponent displayName;
    private Component description;
    Map<String, ChannelOverride> channelOverrides = new HashMap<>();
    int codepoint;
    NativeImage image;
    NativeImage resourcePackOverrideImage;

    /**
     * An empty badge with a name set to "" and null image.
     */
    public static final Badge EMPTY = new Badge("", "", null);

    Badge(String name, String version, NativeImage image) {
        this.name = name;
        this.version = version;
        this.image = image;
    }

    public Badge(String name, ChatBadge badgeVersion) throws IOException, URISyntaxException {
        this.name = name;
        this.version = badgeVersion.getId();
        this.displayName = Component.literal(badgeVersion.getTitle());
        setDescription(badgeVersion.getDescription());

        String[] tryURLs = {
            badgeVersion.getLargeImageUrl(),
            badgeVersion.getMediumImageUrl(),
            badgeVersion.getSmallImageUrl(),
        };
        for (int i = 0; i < tryURLs.length; i++) {
            if (i != 0) {
                TwitchChatMod.LOGGER.info("trying next resolution for badge {}", this.name);
            }
            try {
                URI imageURI = new URI(tryURLs[i]);
                this.image = NativeImage.read(imageURI.toURL().openStream());
                break;
            } catch (URISyntaxException | MalformedURLException e) {
                TwitchChatMod.LOGGER.warn("Couldn't parse {} badge url '{}'", this.name, tryURLs[i]);
                if (i >= tryURLs.length-1) {
                    throw e;
                }
            } catch (IOException e) {
                TwitchChatMod.LOGGER.warn("Couldn't read image data for {} badge url '{}'", this.name, tryURLs[i]);
                if (i >= tryURLs.length-1) {
                    throw e;
                }
            }
        }
    }

    public Badge(User user) throws IOException, URISyntaxException {
        this.name = "@"+user.getLogin();
        this.version = "";
        this.displayName = Component.literal(user.getDisplayName());
        setDescription(user.getDescription());

        try {
            URI imageURI = new URI(user.getProfileImageUrl());
            var image = NativeImage.read(imageURI.toURL().openStream());
            this.image = new NativeImage(69, 69, true);
            image.resizeSubRectTo(0,0, image.getHeight(), image.getHeight(), this.image);
            image.close();
        } catch (URISyntaxException | MalformedURLException e) {
            TwitchChatMod.LOGGER.error("Couldn't parse {} avatar url '{}'", user.getLogin(), user.getProfileImageUrl());
            throw e;
        } catch (IOException e) {
            TwitchChatMod.LOGGER.error("Couldn't read image data for {} avatar url '{}'", user.getLogin(), user.getProfileImageUrl());
            throw e;
        }
    }

    /**
     * A clone constructor to clone a badge.
     * @param badge the badge to clone
     */
    Badge(Badge badge) {
        this.name = badge.name;
        this.version = badge.name;
        this.displayName = badge.displayName;
        this.description = badge.description;
        this.channelOverrides = badge.channelOverrides;
        this.codepoint = badge.codepoint;
        this.image = badge.image;
        this.resourcePackOverrideImage = badge.resourcePackOverrideImage;
    }

    /**
     * @return The name of the badge
     */
    public String getName() {
        return name;
    }

    /**
     * @return The version of the badge
     */
    public String getVersion() {
        return version;
    }

    /**
     * Adds or replaces an override for the given channel.
     * @param channelID The channel ID to add the override for.
     * @param codepoint The codepoint to use this override in a text.
     * @param image The image to use for that channel.
     * @throws IllegalStateException when this badge is not allowed to have channel overrides e.g. it is already a
     * channel override.
     */
    void setChannelOverride(@NotNull String channelID, int codepoint, NativeImage image) throws IllegalStateException {
        if (channelOverrides == null) throw new IllegalStateException("This badge cant have overrides (is it an channel override?");
        this.channelOverrides.put(channelID, new ChannelOverride(channelID, codepoint, image));
    }

    /**
     * Gets the {@link ChannelOverride} for a channel.
     * @param channelID The channelID to get the override from
     * @return The override for the given channel, or null if this badge contains no override for the channel.
     */
    public @Nullable ChannelOverride getChannelOverride(@NotNull String channelID) {
        if (this.channelOverrides == null) return null;
        return this.channelOverrides.get(channelID);
    }

    /**
     * Gets the {@link ChannelOverride} for a channel.
     * @param codePoint The code point to search the override for.
     * @return The override for the given channel, or null if this badge contains no override for the channel.
     */
    public @Nullable ChannelOverride getChannelOverride(int codePoint) {
        if (this.channelOverrides == null) return null;
        for (ChannelOverride override : this.channelOverrides.values()) {
            if (override.getCodepoint() == codePoint) return override;
        }
        return null;
    }

    /**
     * Clears all channel overrides of this badge, if any.
     */
    public void clearChannelOverrides() {
        this.channelOverrides.clear();
    }

    /**
     * @return The display text of the badge.
     */
    public MutableComponent getDisplayName() {
        if (this.displayName == null) {
            return Component.empty();
        }
        return this.displayName.copy();
    }

    /**
     * @param displayName The updated display text.
     */
    public void setDisplayName(MutableComponent displayName) {
        this.displayName = displayName;
    }

    /**
     * @param displayName The updated display text.
     */
    public void setDisplayName(String displayName) {
        setDisplayName(Component.literal(displayName));
    }

    /**
     * @return Whether the badge has a display name.
     */
    public boolean hasDisplayName() {
        return this.displayName != null && !Objects.equals(this.getDisplayName().tryCollapseToString(), "");
    }

    /**
     * @return The description of the badge.
     */
    public Component getDescription() {
        return description;
    }

    /**
     * @param description The updated description text.
     */
    public void setDescription(String description) {
        this.description = Component.literal(description).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(true));
    }

    /**
     * @return Whether the badge has a description.
     */
    public boolean hasDescription() {
        return this.getDescription() != null && !Objects.equals(this.getDescription().tryCollapseToString(), "");
    }

    public HoverEvent getHoverEvent() {
        MutableComponent hoverText = Component.literal(this.name);
        if (this.hasDisplayName()) {
            hoverText = getDisplayName();
        }
        if (this.hasDescription()) {
            hoverText.append("\n").append(this.getDescription());
        }
        hoverText.append(Component.literal("\ntwitchchat:" + this.name).withStyle(style -> style
            .withColor(ChatFormatting.DARK_GRAY)
        ));
        return new HoverEvent.ShowText(hoverText);
    }

    /**
     * @return The code point to use this badge in a text.
     */
    int getCodepoint() {
        return this.codepoint;
    }

    /**
     * @return The code point to use this badge in a text.
     */
    public String getChar() {
        return Character.toString((char) this.codepoint);
    }

    /**
     * @param codepoint The new code point.
     */
    void setCodepoint(int codepoint) {
        this.codepoint = codepoint;
    }

    /**
     * @return The ready to use text component of the badge.
     */
    public Component toText() {
        ClickEvent clickEvent = null;
        if (this.name.startsWith("@")) {
            try {
                var uri = new URI("https://twitch.tv/" + this.name.substring(1));
                clickEvent = new ClickEvent.OpenUrl(uri);
            } catch (URISyntaxException e) {
                TwitchChatMod.LOGGER.error("Failed to create URI for badge click event: {}", e.getMessage());
            }
        }
        final var finalClickEvent = clickEvent;
        return Component.literal(this.getChar()).withStyle(style -> style
            .withFont(BadgeFont.BADGE_FONT)
            .withHoverEvent(this.getHoverEvent())
            .withClickEvent(finalClickEvent)
        );
    }

    /**
     * @return The image of the badge
     */
    public NativeImage image() {
        return hasResourcePackOverride() ? this.resourcePackOverrideImage : this.image;
    }

    public boolean hasResourcePackOverride() {
        return this.resourcePackOverrideImage != null;
    }

    public void unsetResourcePackOverride() {
        this.resourcePackOverrideImage = null;
    }

    /**
     * Loads the badges from the applied resource packs
     */
    public static void loadBadges() {
        String startingPath = "textures/badge";
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        FileToIdConverter finder = new FileToIdConverter(startingPath, ".png");

        Map<Identifier, Resource> resources = finder.listMatchingResources(resourceManager);

        if (resources.isEmpty()) {
            return;
        }

        final String regex = startingPath + "/(?:global|channel/(?<channelName>[a-z0-1_]+))/(?<badgeName>[a-z0-1_]+)\\.png";
        final Pattern pattern = Pattern.compile(regex);
        for (Identifier identifier : resources.keySet()) {
            if (!identifier.getNamespace().equals(BadgeFont.IDENTIFIER.getNamespace())) return;
            Matcher matcher = pattern.matcher(identifier.getPath());
            if (!matcher.matches()) return;

            // TODO: implement new RP support for badges
            TwitchChatMod.LOGGER.error("resource pack support is currently not working.");
            TwitchChatMod.addChatNotification(Component.literal("")
                .append(Component.literal("twitch Chat Bridge Warning: ").withStyle(ChatFormatting.RED))
                .append("You tried to load a resource pack with badge override textures, but these are currently not working due to recent structural changes for badges in version 0.20.0b!")
            );
            return;
            /*
            String channelID = null;
            try {
                String channelName = matcher.group("channelName");
                if (channelName != null) {
                    if (TwitchChatMod.bot == null) {
                        TwitchChatMod.LOGGER.warn("Couldn't add resource pack override of channel '{}' because bot isn't running yet.", channelName);
                        return;
                    }
                    channelID = TwitchChatMod.bot.getUserID(channelName);
                }
            } catch (IllegalArgumentException ignored) {}

            NativeImage image;
            try {
                image = NativeImage.read(resources.get(identifier).open());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            String name = matcher.group("badgeName");
            Badge badge = new Badge(name, "", null);
            badge.resourcePackOverrideImage = image;
            if (channelID == null) {
                TwitchChatMod.BADGES.add(badge);
            } else {
                TwitchChatMod.BADGES.add(channelID, badge);
            }
            */
        }
    }

    public class ChannelOverride {
        final String channelID;
        private final int codepoint;
        final NativeImage image;
        NativeImage resourcePackOverrideImage;

        private ChannelOverride(String channelID, int codepoint, NativeImage image) {
            this.channelID = channelID;
            this.codepoint = codepoint;
            this.image = image;
        }

        /**
         * @return The name of the badge
         */
        public String getChannelID() {
            return channelID;
        }

        /**
         * @return The code point to use this badge in a text.
         */
        int getCodepoint() {
            return this.codepoint;
        }

        /**
         * @return The image of the channel specific override
         */
        public NativeImage image() {
            if (this.resourcePackOverrideImage != null) {
                return this.resourcePackOverrideImage;
            } else if (Badge.this.resourcePackOverrideImage != null) {
                return Badge.this.resourcePackOverrideImage;
            } else {
                return this.image;
            }
        }

        public boolean hasResourcePackOverride() {
            return this.resourcePackOverrideImage != null || Badge.this.hasResourcePackOverride();
        }

        public void unsetResourcePackOverride() {
            this.resourcePackOverrideImage = null;
        }

        /**
         * Turn this override into an actual badge to use.
         * <p> The returned badge cant have channel overrides. Trying to set a channel override on this badge will throw
         * an {@link IllegalStateException}.
         * @return the badge representation of this override.
         */
        Badge toBadge() {
            Badge badge = new Badge(Badge.this);
            badge.channelOverrides = null;
            badge.codepoint = this.codepoint;
            badge.image = this.image;
            badge.resourcePackOverrideImage = this.resourcePackOverrideImage;
            return badge;
        }
    }
}
