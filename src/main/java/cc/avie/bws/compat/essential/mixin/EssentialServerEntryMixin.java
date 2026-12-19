package cc.avie.bws.compat.essential.mixin;

import cc.avie.bws.compat.essential.EssentialServers;
import cc.avie.bws.compat.essential.EssentialTabs;
import cc.avie.bws.gui.ServerStatusLayout;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Only does something if Essential is installed
@Mixin(ServerSelectionList.OnlineServerEntry.class)
public abstract class EssentialServerEntryMixin extends ServerSelectionList.Entry {
	// Space Essential leaves between the heads of friends and the right side of the entry, without the player count
	@Unique
	private static final int HEADS_MARGIN = 24;

	// Essential draws the heads in the first line, next to the player count. The player count is below that line and further
	// to the left here, so the heads go above it.
	@Inject(method = "extractContent", at = @At("HEAD"))
	private void moveFriendsAboveStatus(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		int offset = 0;
		if (EssentialTabs.hasServerMenu()) {
			ServerStatusLayout layout = (ServerStatusLayout) this;
			offset = layout.bws$getStatusRight() + layout.bws$getStatusWidth() + HEADS_MARGIN - this.getContentRight();
		}
		EssentialServers.setFriendsOffset(offset);
	}
}
