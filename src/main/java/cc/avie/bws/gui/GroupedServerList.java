package cc.avie.bws.gui;

import java.util.List;

import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

/**
 * Implemented by the server list.
 */
public interface GroupedServerList extends GroupedList {
	/**
	 * @return all servers in the same group, in the order they are shown
	 */
	List<ServerSelectionList.OnlineServerEntry> bws$getGroup(ServerSelectionList.OnlineServerEntry entry);

	void bws$swap(ServerSelectionList.OnlineServerEntry from, ServerSelectionList.OnlineServerEntry to);

	/**
	 * Moves servers that turned out to have another version, or the right one again.
	 */
	void bws$updateGroups();
}
