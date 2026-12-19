package cc.avie.bws.gui;

/**
 * Implemented by the servers in the list, tells where their player count is.
 */
public interface ServerStatusLayout {
	/**
	 * @return the right side of the ping icon, the player count is next to it
	 */
	int bws$getStatusRight();

	/**
	 * @return the width of the player count without the ping icon
	 */
	int bws$getStatusWidth();
}
