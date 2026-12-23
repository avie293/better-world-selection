package cc.avie.bws.gui;

/**
 * Implemented by both lists.
 */
public interface GroupedList {
	/**
	 * Sorts the entries into their groups again, without changing the scroll position.
	 */
	void bws$regroup();

	/**
	 * @return whether the mouse is over the title that is kept below the pinned entry
	 */
	boolean bws$isOverStickyHeader(double mouseY);
}
