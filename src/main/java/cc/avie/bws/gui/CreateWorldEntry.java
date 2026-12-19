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
		PlusBox.draw(graphics, this.minecraft.font, this, LABEL, hovered);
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
