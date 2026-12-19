package cc.avie.bws.compat.essential;

import java.lang.reflect.Method;

import cc.avie.bws.BetterWorldSelection;

import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Reads what Essential stores about single servers.
 */
public final class EssentialServers {
	// The worlds of friends have the address <uuid>.essential-sps
	private static final String FRIEND_WORLD_SUFFIX = ".essential-sps";

	// All null without Essential
	private static Method isTrusted;
	private static Method getFriends;
	private static Method needsToDraw;

	private static int friendsOffset;

	static {
		try {
			Method trusted = Class.forName("gg.essential.mixins.ext.client.multiplayer.ServerDataExt").getMethod("getEssential$isTrusted");
			Method friends = Class.forName("gg.essential.mixins.ext.client.gui.ServerListEntryNormalExt").getMethod("essential$getFriends");
			needsToDraw = friends.getReturnType().getMethod("needsToDraw");
			getFriends = friends;
			isTrusted = trusted;
		} catch (ClassNotFoundException e) {
			// Essential is not installed
		} catch (ReflectiveOperationException | LinkageError e) {
			disable(e);
		}
	}

	private EssentialServers() {
	}

	/**
	 * @return whether the ping goes through the servers of Essential, so this server does not see the player
	 */
	public static boolean isPingedByEssential(ServerData server, String host) {
		if (isTrusted == null) {
			return false;
		}

		try {
			return host.endsWith(FRIEND_WORLD_SUFFIX) || !(boolean) isTrusted.invoke(server);
		} catch (ReflectiveOperationException e) {
			disable(e);
			return false;
		}
	}

	/**
	 * @return whether the heads of friends are shown on this server
	 */
	public static boolean hasFriends(ServerSelectionList.Entry entry) {
		if (getFriends == null) {
			return false;
		}

		try {
			return (boolean) needsToDraw.invoke(getFriends.invoke(entry));
		} catch (ReflectiveOperationException e) {
			disable(e);
			return false;
		}
	}

	/**
	 * @return how far the heads of friends are moved to the right on the server that is drawn right now
	 */
	public static int getFriendsOffset() {
		return friendsOffset;
	}

	public static void setFriendsOffset(int offset) {
		friendsOffset = offset;
	}

	private static void disable(Throwable cause) {
		isTrusted = null;
		getFriends = null;
		BetterWorldSelection.LOGGER.warn("Could not read the server details of Essential", cause);
	}
}
