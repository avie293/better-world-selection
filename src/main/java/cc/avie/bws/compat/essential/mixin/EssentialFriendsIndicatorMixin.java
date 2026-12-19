package cc.avie.bws.compat.essential.mixin;

import cc.avie.bws.compat.essential.EssentialServers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Draws the heads of friends on a server
@Pseudo
@Mixin(targets = "gg.essential.gui.multiplayer.FriendsIndicator", remap = false)
public class EssentialFriendsIndicatorMixin {
	// The parameters are: x, y, width of the entry, mouse x, mouse y, width of the player count
	@ModifyVariable(method = "extract", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0, remap = false)
	private int moveHeads(int entryWidth) {
		return entryWidth + EssentialServers.getFriendsOffset();
	}
}
