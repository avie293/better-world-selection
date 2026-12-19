package cc.avie.bws.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.network.chat.Component;

/**
 * The small server box in the corner of the server selection screen. Opens the direct connection screen and shows how
 * many players are on the server that was entered there last.
 */
public class DirectConnectionButton extends AbstractButton {
	public static final int WIDTH = 110;
	public static final int HEIGHT = 25;

	private static final Component LABEL = Component.translatable("selectServer.direct");
	private static final Component HIDDEN_ADDRESS = Component.translatable("selectServer.hiddenAddress");

	private static final int PADDING = 6;
	private static final int LABEL_Y = 4;
	private static final int STATUS_Y = 14;

	private static final int ICON_GAP = 4;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int BORDER_COLOR = 0xFF808080;
	private static final int HOVERED_COLOR = 0xFFFFFFFF;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	private final Minecraft minecraft;
	private final ServerStatusPinger pinger;
	private final Runnable openScreen;

	// The last entered server, null if there is none
	private ServerData server;

	public DirectConnectionButton(Minecraft minecraft, ServerStatusPinger pinger, Runnable openScreen) {
		super(0, 0, WIDTH, HEIGHT, LABEL);
		this.minecraft = minecraft;
		this.pinger = pinger;
		this.openScreen = openScreen;
	}

	/**
	 * Asks the last entered server for its players again, has to be called when the screen opens.
	 */
	public void refresh() {
		String address = this.minecraft.options.lastMpIp;
		this.server = ServerPing.start(this.minecraft, this.pinger, address);
		this.setTooltip(this.server == null ? null : Tooltip.create(this.getAddressText(address)));
	}

	// Vanilla has an option to hide the addresses of LAN worlds, for example while streaming
	private Component getAddressText(String address) {
		return this.minecraft.options.hideServerAddress ? HIDDEN_ADDRESS : Component.literal(address);
	}

	@Override
	public void onPress(InputWithModifiers input) {
		this.openScreen.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		Font font = this.minecraft.font;
		graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), BACKGROUND_COLOR);
		graphics.outline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.isHovered() || this.isFocused() ? HOVERED_COLOR : BORDER_COLOR);

		int labelY = this.server == null ? (HEIGHT - font.lineHeight) / 2 + 1 : LABEL_Y;
		graphics.text(font, LABEL, this.getX() + (this.getWidth() - font.width(LABEL)) / 2, this.getY() + labelY, TEXT_COLOR);
		if (this.server != null) {
			this.drawStatus(graphics, font, this.server);
		}
	}

	private void drawStatus(GuiGraphicsExtractor graphics, Font font, ServerData server) {
		Component status = ServerPing.getStatus(server);
		int iconSpace = ServerPing.ICON_WIDTH + ICON_GAP;
		int maxWidth = this.getWidth() - PADDING * 2 - iconSpace;
		int textWidth = status == null ? 0 : Math.min(font.width(status), maxWidth);

		int y = this.getY() + STATUS_Y;
		int x = this.getX() + (this.getWidth() - textWidth - (textWidth > 0 ? iconSpace : ServerPing.ICON_WIDTH)) / 2;
		if (textWidth > 0) {
			// Version names can be longer than the box
			graphics.enableScissor(x, y, x + textWidth, y + font.lineHeight);
			graphics.text(font, status, x, y, ServerPing.getStatusColor(server));
			graphics.disableScissor();
			x += textWidth + ICON_GAP;
		}
		graphics.blitSprite(GuiPipeline.TEXTURED, ServerPing.getIcon(server), x, y, ServerPing.ICON_WIDTH, ServerPing.ICON_HEIGHT);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
