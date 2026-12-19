package cc.avie.bws.gui;

import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

/**
 * Implemented by screens that can show a {@link WorldMenu} on top of their world list.
 */
public interface WorldMenuHolder {
	/**
	 * Opens the menu of a world next to its menu button.
	 */
	void bws$openWorldMenu(WorldSelectionList.WorldListEntry entry, int buttonX, int buttonY, int buttonSize);

	boolean bws$isWorldMenuOpen();
}
