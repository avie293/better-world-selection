package cc.avie.bws.gui;

import java.util.Arrays;
import java.util.List;

import cc.avie.bws.BetterWorldSelection;
import cc.avie.bws.playtime.PlayTimeText;
import cc.avie.bws.playtime.ServerPlayTime;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Shows the server of an entered address like in the server list, but without a name.
 */
public class ServerPreview {
	// Same size as a server in the vanilla list, gets wider if the description does not fit next to the player count
	private static final int MIN_WIDTH = 305;
	private static final int HEIGHT = 36;

	private static final int SCREEN_MARGIN = 10;
	private static final int PADDING = 2;
	private static final int SERVER_ICON_SIZE = 32;
	private static final int TEXT_OFFSET = 35;
	private static final int STATUS_MARGIN = 6;
	private static final int STATUS_GAP = 5;
	private static final int MAX_LINES = 2;

	// Space for the description in the vanilla list, servers center their text with spaces for this width
	private static final int MAX_DESCRIPTION_WIDTH = 267;

	// Position of the player count, with and without the play time below it
	private static final int STATUS_Y = 12;
	private static final int STATUS_Y_WITH_PLAY_TIME = 6;
	private static final int PLAY_TIME_Y = 18;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int BORDER_COLOR = 0xFF808080;
	private static final int TEXT_COLOR = 0xFF808080;

	// Waits until the player stops typing, half entered addresses should not be looked up
	private static final int TYPING_DELAY = 10;

	private static final Component PINGING = Component.translatable("multiplayer.status.pinging");

	private final Minecraft minecraft;
	private final ServerStatusPinger pinger = new ServerStatusPinger();
	private FaviconTexture icon;
	private byte[] iconBytes;

	// Null until something was entered
	private String address;
	private int delay;

	// Null while typing or if the address is not valid
	private ServerData server;
	private String playTime = "";

	public ServerPreview(Minecraft minecraft) {
		this.minecraft = minecraft;
		this.icon = this.createIcon();
	}

	private FaviconTexture createIcon() {
		return FaviconTexture.forServer(this.minecraft.getTextureManager(), BetterWorldSelection.MOD_ID + " preview");
	}

	public void setAddress(String address) {
		if (address.equals(this.address)) {
			return;
		}
		// The address from the last time is already complete
		this.delay = this.address == null ? 1 : TYPING_DELAY;
		this.address = address;
		this.server = null;
		this.pinger.removeAll();
	}

	public void tick() {
		if (this.delay > 0 && --this.delay == 0) {
			this.server = ServerPing.start(this.minecraft, this.pinger, this.address);
			if (this.server != null) {
				this.playTime = PlayTimeText.format(ServerPlayTime.get(this.minecraft, this.address));
			}
		}
		this.pinger.tick();
		this.updateIcon();
	}

	private void updateIcon() {
		byte[] bytes = this.server == null ? null : this.server.getIconBytes();
		if (Arrays.equals(bytes, this.iconBytes)) {
			return;
		}

		this.iconBytes = bytes;
		// Only clearing it would show a missing texture instead of the default icon
		this.icon.close();
		this.icon = this.createIcon();
		if (bytes != null) {
			try {
				this.icon.upload(NativeImage.read(bytes));
			} catch (Exception e) {
				BetterWorldSelection.LOGGER.warn("Invalid icon of the server {}", this.address, e);
			}
		}
	}

	public void draw(GuiGraphicsExtractor graphics, int screenWidth, int y) {
		ServerData server = this.server;
		if (server == null) {
			return;
		}

		int width = Math.min(this.getPreferredWidth(server), screenWidth - SCREEN_MARGIN * 2);
		int x = (screenWidth - width) / 2;
		graphics.fill(x, y, x + width, y + HEIGHT, BACKGROUND_COLOR);
		graphics.outline(x, y, width, HEIGHT, BORDER_COLOR);

		int contentX = x + PADDING;
		int contentY = y + PADDING;
		graphics.blit(GuiPipeline.TEXTURED, this.icon.textureLocation(), contentX, contentY, 0.0F, 0.0F,
				SERVER_ICON_SIZE, SERVER_ICON_SIZE, SERVER_ICON_SIZE, SERVER_ICON_SIZE);

		int statusX = this.drawStatus(graphics, server, x + width - STATUS_MARGIN, contentY);
		this.drawDescription(graphics, server, contentX + TEXT_OFFSET, statusX - STATUS_MARGIN, contentY);
	}

	private int getPreferredWidth(ServerData server) {
		Font font = this.minecraft.font;
		int descriptionWidth = 0;
		for (FormattedCharSequence line : font.split(getDescription(server), MAX_DESCRIPTION_WIDTH)) {
			descriptionWidth = Math.max(descriptionWidth, font.width(line));
		}

		Component status = ServerPing.getStatus(server);
		int statusWidth = (status == null ? 0 : font.width(status)) + STATUS_GAP + ServerPing.ICON_WIDTH;
		int rightWidth = Math.max(statusWidth, font.width(this.playTime));
		return Math.max(MIN_WIDTH, PADDING + TEXT_OFFSET + descriptionWidth + STATUS_MARGIN + rightWidth + STATUS_MARGIN);
	}

	private static Component getDescription(ServerData server) {
		return server.motd == null ? PINGING : server.motd;
	}

	// Returns where the status starts
	private int drawStatus(GuiGraphicsExtractor graphics, ServerData server, int right, int contentY) {
		Font font = this.minecraft.font;
		int y = contentY + (this.playTime.isEmpty() ? STATUS_Y : STATUS_Y_WITH_PLAY_TIME);
		int iconX = right - ServerPing.ICON_WIDTH;
		graphics.blitSprite(GuiPipeline.TEXTURED, ServerPing.getIcon(server), iconX, y, ServerPing.ICON_WIDTH, ServerPing.ICON_HEIGHT);

		Component status = ServerPing.getStatus(server);
		int statusWidth = status == null ? 0 : font.width(status);
		int statusX = iconX - STATUS_GAP - statusWidth;
		if (statusWidth > 0) {
			graphics.text(font, status, statusX, y, ServerPing.getStatusColor(server));
		}
		PlayTimeText.drawRightAligned(graphics, font, this.playTime, right, contentY + PLAY_TIME_Y);

		// Same tooltips as in the server list
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		if (mouseY >= y && mouseY < y + font.lineHeight) {
			if (mouseX >= iconX && mouseX < right && server.state() == ServerData.State.SUCCESSFUL) {
				graphics.setTooltipForNextFrame(Component.translatable("multiplayer.status.ping", server.ping), mouseX, mouseY);
			} else if (mouseX >= statusX && mouseX < iconX - STATUS_GAP && !server.playerList.isEmpty()) {
				graphics.setTooltipForNextFrame(server.playerList.stream().map(Component::getVisualOrderText).toList(), mouseX, mouseY);
			}
		}
		return Math.min(statusX, right - font.width(this.playTime));
	}

	private void drawDescription(GuiGraphicsExtractor graphics, ServerData server, int x, int right, int contentY) {
		Font font = this.minecraft.font;
		List<FormattedCharSequence> lines = font.split(getDescription(server), Math.max(right - x, 1));
		int count = Math.min(lines.size(), MAX_LINES);

		int y = contentY + (SERVER_ICON_SIZE - count * font.lineHeight) / 2;
		for (FormattedCharSequence line : lines.subList(0, count)) {
			graphics.text(font, line, x, y, TEXT_COLOR);
			y += font.lineHeight;
		}
	}

	public void close() {
		this.delay = 0;
		this.server = null;
		this.pinger.removeAll();
		this.icon.close();
	}
}
