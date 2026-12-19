package cc.avie.bws.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class WorldGroupHeader extends WorldSelectionList.Entry implements GroupHeader {
	private final Font font;
	private final Component label;

	public WorldGroupHeader(Font font, Component label) {
		this.font = font;
		this.label = label;
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		GroupHeader.draw(graphics, this.font, this, this.label);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return false;
	}

	@Override
	public Component getNarration() {
		return this.label;
	}
}
