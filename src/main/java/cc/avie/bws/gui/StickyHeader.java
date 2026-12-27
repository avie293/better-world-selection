package cc.avie.bws.gui;

import java.util.List;

import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

/**
 * The title of the group that is scrolled through, kept below the pinned entry.
 * The title of the next group pushes it up and out.
 *
 * @param header the title to keep
 * @param y where to draw it, above {@code top} while it is being pushed out
 */
public record StickyHeader(GroupHeader header, int y, int height) {
	/**
	 * @param entries all entries of the list, in the order they are shown
	 * @param top the bottom of the pinned entry
	 * @return null while the title of the first visible group is still in its own place, or below the last group
	 */
	public static StickyHeader find(List<? extends ObjectSelectionList.Entry<?>> entries, int top) {
		ObjectSelectionList.Entry<?> current = null;
		ObjectSelectionList.Entry<?> next = null;
		for (ObjectSelectionList.Entry<?> entry : entries) {
			// The LAN worlds below the last group belong to none of them
			if (entry instanceof GroupHeader || entry instanceof ServerSelectionList.LANHeader) {
				if (entry.getY() < top) {
					current = entry instanceof GroupHeader ? entry : null;
				} else {
					next = entry;
					break;
				}
			}
		}

		if (current == null) {
			return null;
		}

		int height = current.getHeight();
		int y = next == null ? top : Math.min(top, next.getY() - height);
		return new StickyHeader((GroupHeader) current, y, height);
	}

	/**
	 * @return where the scrolling entries start to be visible
	 */
	public static int visibleTop(List<? extends ObjectSelectionList.Entry<?>> entries, int top) {
		StickyHeader sticky = find(entries, top);
		return sticky == null ? top : sticky.bottom();
	}

	/**
	 * @return whether the entry belongs to a group, so the title of that group can be kept above it
	 */
	public static boolean isInGroup(List<? extends ObjectSelectionList.Entry<?>> entries, ObjectSelectionList.Entry<?> entry) {
		boolean inGroup = false;
		for (ObjectSelectionList.Entry<?> other : entries) {
			if (other == entry) {
				return inGroup;
			}
			if (other instanceof GroupHeader || other instanceof ServerSelectionList.LANHeader) {
				inGroup = other instanceof GroupHeader;
			}
		}
		return false;
	}

	public int bottom() {
		return this.y + this.height;
	}
}
