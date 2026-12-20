package cc.avie.bws.gui;

import cc.avie.bws.BetterWorldSelection;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.resources.Identifier;

/**
 * The button with the three dots on the right side of a list entry, opens its {@link DropdownMenu}.
 */
public final class MenuButton {
	public static final int SIZE = 20;

	// Space between the button and the right side of the entry
	public static final int MARGIN = 6;

	private static final Identifier ICON = Identifier.fromNamespaceAndPath(BetterWorldSelection.MOD_ID, "gui/buttons/more_options.png");
	private static final int ICON_SIZE = 16;

	// Same colors as the frame around the selected entry
	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int BORDER_COLOR = 0xFF808080;
	private static final int BORDER_HOVERED_COLOR = 0xFFFFFFFF;

	private MenuButton() {
	}

	public static void draw(GuiGraphicsExtractor graphics, ObjectSelectionList.Entry<?> entry, boolean entryHovered) {
		int x = getX(entry);
		int y = getY(entry);
		boolean hovered = entryHovered && isMouseOver(entry, graphics.mouseX(), graphics.mouseY());
		int iconOffset = (SIZE - ICON_SIZE) / 2;

		graphics.fill(x, y, x + SIZE, y + SIZE, BACKGROUND_COLOR);
		graphics.outline(x, y, SIZE, SIZE, hovered ? BORDER_HOVERED_COLOR : BORDER_COLOR);
		graphics.blit(GuiPipeline.TEXTURED, ICON, x + iconOffset, y + iconOffset, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
	}

	public static int getX(ObjectSelectionList.Entry<?> entry) {
		return entry.getContentRight() - MARGIN - SIZE;
	}

	public static int getY(ObjectSelectionList.Entry<?> entry) {
		return entry.getContentYMiddle() - SIZE / 2;
	}

	public static boolean isMouseOver(ObjectSelectionList.Entry<?> entry, double mouseX, double mouseY) {
		int x = getX(entry);
		int y = getY(entry);
		return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
	}
}
