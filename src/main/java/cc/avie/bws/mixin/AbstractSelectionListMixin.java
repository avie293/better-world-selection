package cc.avie.bws.mixin;

import java.util.function.Predicate;

import cc.avie.bws.gui.GroupHeader;

import net.minecraft.client.gui.components.AbstractSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListMixin {
	// Skips the titles of the groups when using the arrow keys
	@ModifyArg(
		method = "nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;Ljava/util/function/Predicate;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;"
		),
		index = 1
	)
	private Predicate<Object> skipGroupHeaders(Predicate<Object> canSelect) {
		return canSelect.and(entry -> !(entry instanceof GroupHeader));
	}
}
