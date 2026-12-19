package cc.avie.bws.gui;

import java.util.List;

import com.mojang.blaze3d.Blaze3D;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * The dropdown with the options of a single world.
 */
public class WorldMenu {
	private static final int ITEM_HEIGHT = 16;
	private static final int TEXT_PADDING = 6;
	private static final int BORDER = 1;
	// Space between the menu button and the menu
	private static final int BUTTON_GAP = 2;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int BORDER_COLOR = 0xFF808080;
	private static final int HOVERED_COLOR = 0xFF404040;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int INACTIVE_TEXT_COLOR = 0xFF606060;

	private final Font font;
	private final List<Item> items;
	private final int x;
	private final int y;
	private final int width;
	private final int height;

	public WorldMenu(Font font, WorldSelectionList.WorldListEntry entry, int buttonX, int buttonY, int buttonSize, int screenHeight) {
		LevelSummary summary = entry.getLevelSummary();

		this.font = font;
		this.items = List.of(
				new Item(summary.primaryActionMessage(), summary.primaryActionActive(), entry::joinWorld),
				new Item(Component.translatable("selectWorld.edit"), summary.canEdit(), entry::editWorld),
				new Item(Component.translatable("selectWorld.recreate"), summary.canRecreate(), entry::recreateWorld),
				new Item(Component.translatable("selectWorld.edit.openFolder"), true, () -> openFolder(summary)),
				new Item(Component.translatable("selectWorld.delete"), summary.canDelete(), entry::deleteWorld)
		);

		int textWidth = 0;
		for (Item item : this.items) {
			textWidth = Math.max(textWidth, font.width(item.label()));
		}
		this.width = textWidth + (TEXT_PADDING + BORDER) * 2;
		this.height = this.items.size() * ITEM_HEIGHT + BORDER * 2;

		// Aligned to the right side of the button, above it if there is no space below
		this.x = buttonX + buttonSize - this.width;
		int below = buttonY + buttonSize + BUTTON_GAP;
		this.y = below + this.height <= screenHeight ? below : buttonY - BUTTON_GAP - this.height;
	}

	public void draw(GuiGraphicsExtractor graphics) {
		graphics.fill(this.x, this.y, this.x + this.width, this.y + this.height, BACKGROUND_COLOR);
		graphics.outline(this.x, this.y, this.width, this.height, BORDER_COLOR);

		Item hovered = this.getItemAt(graphics.mouseX(), graphics.mouseY());
		int itemY = this.y + BORDER;
		for (Item item : this.items) {
			if (item == hovered && item.active()) {
				graphics.fill(this.x + BORDER, itemY, this.x + this.width - BORDER, itemY + ITEM_HEIGHT, HOVERED_COLOR);
			}
			int textY = itemY + (ITEM_HEIGHT - this.font.lineHeight) / 2 + 1;
			graphics.text(this.font, item.label(), this.x + BORDER + TEXT_PADDING, textY, item.active() ? TEXT_COLOR : INACTIVE_TEXT_COLOR);
			itemY += ITEM_HEIGHT;
		}
	}

	/**
	 * Runs the clicked option.
	 *
	 * @return whether the menu should close
	 */
	public boolean click(MouseButtonEvent event) {
		if (!this.isMouseOver(event.x(), event.y())) {
			return true;
		}

		Item item = this.getItemAt(event.x(), event.y());
		if (!event.isLeftMouse() || item == null || !item.active()) {
			return false;
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
		item.action().run();
		return true;
	}

	private static void openFolder(LevelSummary summary) {
		Blaze3D.openPath(Minecraft.getInstance().getLevelSource().getLevelPath(summary.getLevelId()));
	}

	private boolean isMouseOver(double mouseX, double mouseY) {
		return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
	}

	private Item getItemAt(double mouseX, double mouseY) {
		int top = this.y + BORDER;
		if (!this.isMouseOver(mouseX, mouseY) || mouseY < top) {
			return null;
		}
		int index = (int) (mouseY - top) / ITEM_HEIGHT;
		return index < this.items.size() ? this.items.get(index) : null;
	}

	private record Item(Component label, boolean active, Runnable action) {
	}
}
