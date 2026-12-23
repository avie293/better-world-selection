package cc.avie.bws.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ServerGroupHeader extends ServerSelectionList.Entry implements GroupHeader {
	private final Font font;
	private final Component label;

	public ServerGroupHeader(Font font, Component label) {
		this.font = font;
		this.label = label;
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		this.extractAt(graphics, this.getY());
	}

	@Override
	public void extractAt(GuiGraphicsExtractor graphics, int y) {
		GroupHeader.draw(graphics, this.font, this, this.label, y);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return false;
	}

	@Override
	public void join() {
	}

	@Override
	protected boolean matches(ServerSelectionList.Entry entry) {
		return false;
	}

	@Override
	public Component getNarration() {
		return this.label;
	}
}
