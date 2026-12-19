package cc.avie.bws.gui;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Util;

/**
 * The small server box in the corner of the server selection screen. Opens the direct connection screen and shows how
 * many players are on the server that was entered there last.
 */
public class DirectConnectionButton extends AbstractButton {
	public static final int WIDTH = 110;
	public static final int HEIGHT = 25;

	private static final Component LABEL = Component.translatable("selectServer.direct");

	private static final int PADDING = 6;
	private static final int LABEL_Y = 4;
	private static final int STATUS_Y = 14;

	// Same size as in the server list
	private static final int ICON_WIDTH = 10;
	private static final int ICON_HEIGHT = 8;
	private static final int ICON_GAP = 4;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int BORDER_COLOR = 0xFF808080;
	private static final int HOVERED_COLOR = 0xFFFFFFFF;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int STATUS_COLOR = 0xFF808080;
	private static final int INCOMPATIBLE_COLOR = 0xFFFF5555;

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
		if (address.isBlank() || !ServerAddress.isValidAddress(address)) {
			this.server = null;
			return;
		}

		ServerData server = new ServerData("", address, ServerData.Type.OTHER);
		server.setState(ServerData.State.PINGING);
		this.server = server;
		// Looking up the address can take a while
		Util.nonCriticalIoPool().execute(() -> this.ping(server));
	}

	private void ping(ServerData server) {
		try {
			this.pinger.pingServer(server, () -> {
			}, () -> {
				boolean compatible = server.protocol == SharedConstants.getCurrentVersion().protocolVersion();
				server.setState(compatible ? ServerData.State.SUCCESSFUL : ServerData.State.INCOMPATIBLE);
			}, EventLoopGroupHolder.remote(this.minecraft.options.useNativeTransport()));
		} catch (Exception e) {
			server.setState(ServerData.State.UNREACHABLE);
		}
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
		ServerData.State state = server.state();
		boolean incompatible = state == ServerData.State.INCOMPATIBLE;
		Component status = incompatible ? server.version : server.status;
		int iconSpace = ICON_WIDTH + ICON_GAP;
		int maxWidth = this.getWidth() - PADDING * 2 - iconSpace;
		int textWidth = status == null ? 0 : Math.min(font.width(status), maxWidth);

		int y = this.getY() + STATUS_Y;
		int x = this.getX() + (this.getWidth() - textWidth - (textWidth > 0 ? iconSpace : ICON_WIDTH)) / 2;
		if (textWidth > 0) {
			// Version names can be longer than the box
			graphics.enableScissor(x, y, x + textWidth, y + font.lineHeight);
			graphics.text(font, status, x, y, incompatible ? INCOMPATIBLE_COLOR : STATUS_COLOR);
			graphics.disableScissor();
			x += textWidth + ICON_GAP;
		}
		graphics.blitSprite(GuiPipeline.TEXTURED, getIcon(server), x, y, ICON_WIDTH, ICON_HEIGHT);
	}

	// Same icons and limits as in the server list
	private static Identifier getIcon(ServerData server) {
		String name = switch (server.state()) {
			case INCOMPATIBLE -> "incompatible";
			case UNREACHABLE -> "unreachable";
			case SUCCESSFUL -> {
				if (server.ping < 150L) {
					yield "ping_5";
				} else if (server.ping < 300L) {
					yield "ping_4";
				} else if (server.ping < 600L) {
					yield "ping_3";
				} else if (server.ping < 1000L) {
					yield "ping_2";
				}
				yield "ping_1";
			}
			// Vanilla only empties the status if the server did not answer
			default -> server.status == CommonComponents.EMPTY ? "unreachable" : "pinging_" + getAnimationFrame();
		};
		return Identifier.withDefaultNamespace("server_list/" + name);
	}

	// Moves from 1 to 5 and back
	private static int getAnimationFrame() {
		int frame = (int) (Util.getMillis() / 100L % 8L);
		return (frame > 4 ? 8 - frame : frame) + 1;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
