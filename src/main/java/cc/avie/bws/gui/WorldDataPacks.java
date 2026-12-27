package cc.avie.bws.gui;

import java.io.IOException;
import java.util.List;

import cc.avie.bws.BetterWorldSelection;
import cc.avie.bws.mixin.LevelStorageAccessInvoker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.ConfirmExperimentalFeaturesScreen;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.ReportedNbtException;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * Changes the data packs of an existing world with the screen from the world creation.
 */
public final class WorldDataPacks {
	private WorldDataPacks() {
	}

	public static void openScreen(Minecraft minecraft, Screen parent, LevelStorageSource.LevelStorageAccess access) {
		WorldDataConfiguration saved;
		try {
			saved = LevelStorageSource.readDataConfig(access.getUnfixedDataTag(false));
		} catch (IOException | NbtException | ReportedNbtException e) {
			showError(minecraft, access, e);
			return;
		}

		// Selects the same packs the world would be loaded with
		PackRepository packs = ServerPacksSource.createPackRepository(access);
		MinecraftServer.configurePackRepository(packs, saved, false, false);
		openScreen(minecraft, parent, access, packs, saved);
	}

	private static void openScreen(Minecraft minecraft, Screen parent, LevelStorageSource.LevelStorageAccess access, PackRepository packs, WorldDataConfiguration saved) {
		minecraft.gui.setScreen(new PackSelectionScreen(
				packs,
				changed -> apply(minecraft, parent, access, changed, saved),
				access.getLevelPath(LevelResource.DATAPACK_DIR),
				Component.translatable("dataPack.title")
		));
	}

	private static void apply(Minecraft minecraft, Screen parent, LevelStorageSource.LevelStorageAccess access, PackRepository packs, WorldDataConfiguration saved) {
		FeatureFlagSet features = packs.getRequestedFeatureFlags();
		if (features.isSubsetOf(saved.enabledFeatures()) || !FeatureFlags.isExperimental(features)) {
			save(minecraft, access, packs, saved);
			minecraft.gui.setScreen(parent);
			return;
		}

		// Newly enabled experimental features need a confirmation, same as in the world creation
		minecraft.gui.setScreen(new ConfirmExperimentalFeaturesScreen(packs.getSelectedPacks(), confirmed -> {
			if (confirmed) {
				save(minecraft, access, packs, saved);
				minecraft.gui.setScreen(parent);
			} else {
				openScreen(minecraft, parent, access, packs, saved);
			}
		}));
	}

	private static void save(Minecraft minecraft, LevelStorageSource.LevelStorageAccess access, PackRepository packs, WorldDataConfiguration saved) {
		// Packs that are in neither of the lists are new to the game and would be enabled automatically
		List<String> enabled = List.copyOf(packs.getSelectedIds());
		List<String> disabled = packs.getAvailableIds().stream().filter(id -> !enabled.contains(id)).toList();
		if (enabled.equals(saved.dataPacks().getEnabled()) && disabled.equals(saved.dataPacks().getDisabled())) {
			return;
		}

		// Features stay enabled, even if their pack was removed. Vanilla enables the pack again when loading the world, and
		// turning a feature off could remove its blocks and items from the world.
		FeatureFlagSet features = saved.enabledFeatures().join(packs.getRequestedFeatureFlags());
		WorldDataConfiguration changed = new WorldDataConfiguration(new DataPackConfig(enabled, disabled), features);
		try {
			((LevelStorageAccessInvoker) access).bws$modifyLevelData(data -> {
				// Not written if only the default features are enabled, the old value would stay
				data.remove(WorldDataConfiguration.ENABLED_FEATURES_ID);
				data.store(WorldDataConfiguration.MAP_CODEC, changed);
			});
		} catch (IOException | NbtException | ReportedNbtException e) {
			showError(minecraft, access, e);
		}
	}

	private static void showError(Minecraft minecraft, LevelStorageSource.LevelStorageAccess access, Exception e) {
		BetterWorldSelection.LOGGER.error("Failed to access the data packs of world '{}'", access.getLevelId(), e);
		SystemToast.onWorldAccessFailure(minecraft, access.getLevelId());
	}
}
