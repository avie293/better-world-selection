package cc.avie.bws.compat.essential;

import java.lang.reflect.Method;

import cc.avie.bws.BetterWorldSelection;

/**
 * Essential adds the tabs "Favorites", "Friends" and "Discover" to the server selection. Favorites is the normal server
 * list, the other ones are filled by Essential and can't be changed by the player.
 */
public final class EssentialTabs {
	private static final int FAVORITES = 0;
	private static final int FRIENDS = 1;

	// All null without Essential
	private static Object config;
	private static Method isEnabled;
	private static Method getCurrentTab;

	static {
		try {
			Class<?> type = Class.forName("gg.essential.config.EssentialConfig");
			isEnabled = type.getMethod("getEssentialFull");
			getCurrentTab = type.getMethod("getCurrentMultiplayerTab");
			config = type.getField("INSTANCE").get(null);
		} catch (ClassNotFoundException e) {
			// Essential is not installed
		} catch (ReflectiveOperationException | LinkageError e) {
			disable(e);
		}
	}

	private EssentialTabs() {
	}

	/**
	 * @return whether the server selection has the tabs, they can be turned off in the settings of Essential
	 */
	public static boolean isEnabled() {
		return config != null && (boolean) call(isEnabled, false);
	}

	/**
	 * @return whether the server list shows the servers of Essential instead of the saved ones
	 */
	public static boolean isCustomTabOpen() {
		return getOpenTab() != FAVORITES;
	}

	public static boolean isFriendsTabOpen() {
		return getOpenTab() == FRIENDS;
	}

	/**
	 * @return whether the servers have a menu. The ones in Discover look like in vanilla, Essential replaces their ping icon
	 * with a download button.
	 */
	public static boolean hasServerMenu() {
		int tab = getOpenTab();
		return tab == FAVORITES || tab == FRIENDS;
	}

	private static int getOpenTab() {
		return isEnabled() ? (int) call(getCurrentTab, FAVORITES) : FAVORITES;
	}

	private static Object call(Method method, Object fallback) {
		try {
			return method.invoke(config);
		} catch (ReflectiveOperationException e) {
			disable(e);
			return fallback;
		}
	}

	private static void disable(Throwable cause) {
		config = null;
		BetterWorldSelection.LOGGER.warn("Could not read the server tabs of Essential", cause);
	}
}
