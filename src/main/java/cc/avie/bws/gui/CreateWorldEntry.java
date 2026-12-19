package cc.avie.bws.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The first entry of the world list, looks like an empty world and creates a new one.
 * It stays at the top while the worlds scroll below it.
 */
public class CreateWorldEntry extends WorldSelectionList.Entry {
	private static final Component LABEL = Component.translatable("selectWorld.create");

	// Same size as the preview of a world
	private static final int ICON_SIZE = 32;
	private static final int PLUS_SIZE = 12;
	private static final int PLUS_THICKNESS = 2;

	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int COLOR = 0xFF808080;
	private static final int HOVERED_COLOR = 0xFFFFFFFF;

	private final Minecraft minecraft;
	private final WorldSelectionList list;

	public CreateWorldEntry(Minecraft minecraft, WorldSelectionList list) {
		this.minecraft = minecraft;
		this.list = list;
	}

	// The list moves all entries up while scrolling, this undoes it
	@Override
	public void setY(int y) {
		super.setY(y + (int) this.list.scrollAmount());
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		int color = hovered ? HOVERED_COLOR : COLOR;
		int x = this.getContentX();
		int y = this.getContentY();

		graphics.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, BACKGROUND_COLOR);
		graphics.outline(x, y, ICON_SIZE, ICON_SIZE, color);

		int plusStart = (ICON_SIZE - PLUS_SIZE) / 2;
		int lineStart = (ICON_SIZE - PLUS_THICKNESS) / 2;
		graphics.fill(x + plusStart, y + lineStart, x + plusStart + PLUS_SIZE, y + lineStart + PLUS_THICKNESS, color);
		graphics.fill(x + lineStart, y + plusStart, x + lineStart + PLUS_THICKNESS, y + plusStart + PLUS_SIZE, color);

		// Same position as the game mode of a world
		int textX = (x + this.getContentRight() - this.minecraft.font.width(LABEL)) / 2;
		int textY = this.getContentYMiddle() - this.minecraft.font.lineHeight / 2;
		graphics.text(this.minecraft.font, LABEL, textX, textY, color);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse()) {
			this.createWorld();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isSelection()) {
			this.createWorld();
			return true;
		}
		return super.keyPressed(event);
	}

	private void createWorld() {
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
		CreateWorldScreen.openFresh(this.minecraft, this.list::returnToScreen);
	}

	@Override
	public Component getNarration() {
		return Component.translatable("narrator.select", LABEL);
	}
}
