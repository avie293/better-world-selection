package cc.avie.bws.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;

/**
 * The title above a group of entries. Can't be selected.
 */
public interface GroupHeader {
	int HEIGHT = 16;

	int TEXT_COLOR = 0xFFFFFFFF;
	int LINE_COLOR = 0xFF808080;
	// Space between the text and the line
	int LINE_GAP = 6;

	/**
	 * Draws the title at another height, used to keep it below the pinned entry.
	 */
	void extractAt(GuiGraphicsExtractor graphics, int y);

	static void draw(GuiGraphicsExtractor graphics, Font font, ObjectSelectionList.Entry<?> entry, Component label, int y) {
		int x = entry.getContentX();
		int middle = y + entry.getHeight() / 2;
		graphics.text(font, label, x, middle - font.lineHeight / 2, TEXT_COLOR);
		graphics.fill(x + font.width(label) + LINE_GAP, middle, entry.getContentRight(), middle + 1, LINE_COLOR);
	}
}
