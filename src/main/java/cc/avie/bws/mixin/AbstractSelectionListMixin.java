package cc.avie.bws.mixin;

import java.util.function.Predicate;

import cc.avie.bws.gui.GroupHeader;
import cc.avie.bws.gui.GroupedList;

import net.minecraft.client.gui.components.AbstractSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

	// The entries behind the title that is kept below the pinned entry can't be clicked or hovered
	// The type of the entries is not visible from here, so the result is replaced through the callback
	@Inject(method = "getEntryAtPosition", at = @At("RETURN"), cancellable = true)
	private void skipBehindStickyHeader(double mouseX, double mouseY, CallbackInfoReturnable<?> cir) {
		if (cir.getReturnValue() != null && (Object) this instanceof GroupedList list && list.bws$isOverStickyHeader(mouseY)) {
			cir.setReturnValue(null);
		}
	}
}
