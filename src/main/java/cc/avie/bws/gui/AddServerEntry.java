package cc.avie.bws.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The first entry of the server list, looks like an empty server and adds a new one.
 * It stays at the top while the servers scroll below it.
 */
public class AddServerEntry extends ServerSelectionList.Entry {
	private static final Component LABEL = Component.translatable("selectServer.add");

	private final Minecraft minecraft;
	private final ServerSelectionList list;
	private final Runnable addServer;

	public AddServerEntry(Minecraft minecraft, ServerSelectionList list, Runnable addServer) {
		this.minecraft = minecraft;
		this.list = list;
		this.addServer = addServer;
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
			this.join();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isSelection()) {
			this.join();
			return true;
		}
		return super.keyPressed(event);
	}

	// Vanilla calls this for the main action of an entry
	@Override
	public void join() {
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
		this.addServer.run();
	}

	@Override
	protected boolean matches(ServerSelectionList.Entry entry) {
		return entry instanceof AddServerEntry;
	}

	@Override
	public Component getNarration() {
		return Component.translatable("narrator.select", LABEL);
	}
}
