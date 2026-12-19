package cc.avie.bws.group;

/**
 * Implemented by the vanilla server data. Both values are saved in the server list, so they survive editing the server.
 */
public interface GroupedServer {
	boolean bws$isFavorite();

	void bws$setFavorite(boolean favorite);

	/**
	 * @return whether the server had another version the last time it answered
	 */
	boolean bws$isIncompatible();

	void bws$setIncompatible(boolean incompatible);
}
