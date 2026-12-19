package cc.avie.bws.gui;

import net.minecraft.client.gui.components.ObjectSelectionList;

/**
 * Implemented by screens that can show a {@link DropdownMenu} on top of their list.
 *
 * @param <E> the entries that have a menu
 */
public interface DropdownMenuHolder<E extends ObjectSelectionList.Entry<?>> {
	/**
	 * Selects the entry and opens its menu next to its {@link MenuButton}.
	 */
	void bws$openMenu(E entry);

	boolean bws$isMenuOpen();
}
