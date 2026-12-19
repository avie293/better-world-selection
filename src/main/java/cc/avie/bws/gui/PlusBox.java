package cc.avie.bws.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;

/**
 * Draws the content of the pinned entries: a plus instead of the icon and a centered label.
 */
final class PlusBox {
	// Same size as the icon of a world or server
	private static final int ICON_SIZE = 32;
	private static final int PLUS_SIZE = 12;
	private static final int PLUS_THICKNESS = 2;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int COLOR = 0xFF808080;
	private static final int HOVERED_COLOR = 0xFFFFFFFF;

	private PlusBox() {
	}

	static void draw(GuiGraphicsExtractor graphics, Font font, ObjectSelectionList.Entry<?> entry, Component label, boolean hovered) {
		int color = hovered ? HOVERED_COLOR : COLOR;
		int x = entry.getContentX();
		int y = entry.getContentY();

		graphics.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, BACKGROUND_COLOR);
		graphics.outline(x, y, ICON_SIZE, ICON_SIZE, color);

		int plusStart = (ICON_SIZE - PLUS_SIZE) / 2;
		int lineStart = (ICON_SIZE - PLUS_THICKNESS) / 2;
		graphics.fill(x + plusStart, y + lineStart, x + plusStart + PLUS_SIZE, y + lineStart + PLUS_THICKNESS, color);
		graphics.fill(x + lineStart, y + plusStart, x + lineStart + PLUS_THICKNESS, y + plusStart + PLUS_SIZE, color);

		// Same position as the game mode of a world
		int textX = (x + entry.getContentRight() - font.width(label)) / 2;
		int textY = entry.getContentYMiddle() - font.lineHeight / 2;
		graphics.text(font, label, textX, textY, color);
	}
}
