package cc.avie.bws.gui;

import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

/**
 * Implemented by the server selection screen.
 */
public interface ServerMenuHolder extends DropdownMenuHolder<ServerSelectionList.Entry> {
	void bws$addServer();
}
