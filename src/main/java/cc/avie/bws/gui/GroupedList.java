package cc.avie.bws.gui;

/**
 * Implemented by both lists.
 */
public interface GroupedList {
	/**
	 * Sorts the entries into their groups again, without changing the scroll position.
	 */
	void bws$regroup();
}
