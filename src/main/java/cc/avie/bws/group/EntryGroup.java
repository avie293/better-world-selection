package cc.avie.bws.group;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * The groups of both lists, in the order they are shown.
 */
public enum EntryGroup {
	FAVORITES("favorites", "favorites"),
	NORMAL("worlds", "servers"),
	INCOMPATIBLE("incompatible", "incompatible");

	private final Component worldLabel;
	private final Component serverLabel;

	EntryGroup(String worldKey, String serverKey) {
		this.worldLabel = Component.translatable("better-world-selection.group." + worldKey);
		this.serverLabel = Component.translatable("better-world-selection.group." + serverKey);
	}

	public Component getWorldLabel() {
		return this.worldLabel;
	}

	public Component getServerLabel() {
		return this.serverLabel;
	}

	public static EntryGroup of(LevelSummary world) {
		if (FavoriteWorlds.contains(world.getLevelId())) {
			return FAVORITES;
		}
		// Broken worlds have no version, asking for it would crash
		boolean incompatible = isBroken(world) || !world.isCompatible() || world.requiresManualConversion() || world.shouldBackup();
		return incompatible ? INCOMPATIBLE : NORMAL;
	}

	public static EntryGroup of(GroupedServer server) {
		if (server.bws$isFavorite()) {
			return FAVORITES;
		}
		return server.bws$isIncompatible() ? INCOMPATIBLE : NORMAL;
	}

	/**
	 * @return whether the world has no readable game mode and version
	 */
	public static boolean isBroken(LevelSummary world) {
		return world instanceof LevelSummary.CorruptedLevelSummary || world instanceof LevelSummary.SymlinkLevelSummary;
	}
}
