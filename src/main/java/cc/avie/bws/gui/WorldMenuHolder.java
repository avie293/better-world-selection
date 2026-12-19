package cc.avie.bws.gui;

import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

/**
 * Implemented by the world selection screen, but not by the world upload to Realms, which uses the same list.
 */
public interface WorldMenuHolder extends DropdownMenuHolder<WorldSelectionList.WorldListEntry> {
}
