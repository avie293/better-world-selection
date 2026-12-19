package cc.avie.bws.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import cc.avie.bws.gui.AddServerEntry;
import cc.avie.bws.gui.ServerMenuHolder;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Mostly the same changes as in WorldSelectionListMixin
@Mixin(ServerSelectionList.class)
public abstract class ServerSelectionListMixin extends ObjectSelectionList<ServerSelectionList.Entry> {
	// Space on both sides of the entries, the scrollbar (6 wide) has to fit into the right one
	@Unique
	private static final int SIDE_MARGIN = 10;

	@Unique
	private static final int SCROLLBAR_GAP = 2;

	@Shadow
	@Final
	private JoinMultiplayerScreen screen;

	private ServerSelectionListMixin(Minecraft minecraft, int width, int height, int y, int entryHeight) {
		super(minecraft, width, height, y, entryHeight);
	}

	@ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
	private int useFullWidth(int original) {
		return this.width - SIDE_MARGIN * 2;
	}

	@WrapOperation(
		method = "refreshEntries",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;replaceEntries(Ljava/util/Collection;)V")
	)
	private void addAddServerEntry(ServerSelectionList list, Collection<ServerSelectionList.Entry> entries, Operation<Void> original) {
		List<ServerSelectionList.Entry> withPinned = new ArrayList<>(entries);
		withPinned.addFirst(new AddServerEntry(this.minecraft, list, ((ServerMenuHolder) this.screen)::bws$addServer));
		original.call(list, withPinned);
	}

	// Vanilla uses the positions in the saved server list here, the pinned entry moves all servers down by one
	@Override
	protected void swap(int from, int to) {
		AddServerEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			super.swap(from, to);
			return;
		}
		super.swap(from + 1, to + 1);
		this.scrollBelow(pinned, this.children().get(to + 1));
	}

	// Cuts off the servers below the pinned entry, so they don't show up behind it
	@Override
	protected void extractListItems(GuiGraphicsExtractor graphics) {
		AddServerEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			super.extractListItems(graphics);
			return;
		}

		this.extractItem(graphics, pinned);

		int top = pinned.getY() + pinned.getHeight();
		graphics.enableScissor(this.getX(), top, this.getRight(), this.getBottom());
		for (ServerSelectionList.Entry entry : this.children()) {
			if (entry != pinned && entry.getY() + entry.getHeight() > top && entry.getY() < this.getBottom()) {
				this.extractItem(graphics, entry);
			}
		}
		graphics.disableScissor();
	}

	// Vanilla only scrolls the selected server to the top of the list, where the pinned entry covers it
	@Inject(method = "setSelected(Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$Entry;)V", at = @At("TAIL"))
	private void scrollBelowPinnedEntry(ServerSelectionList.Entry entry, CallbackInfo ci) {
		AddServerEntry pinned = this.getPinnedEntry();
		if (entry != null && pinned != null && entry != pinned) {
			this.scrollBelow(pinned, entry);
		}
	}

	@Unique
	private void scrollBelow(AddServerEntry pinned, ServerSelectionList.Entry entry) {
		int covered = pinned.getY() + pinned.getHeight() - entry.getY();
		if (covered > 0) {
			this.setScrollAmount(this.scrollAmount() - covered);
		}
	}

	@Unique
	private AddServerEntry getPinnedEntry() {
		return !this.children().isEmpty() && this.children().getFirst() instanceof AddServerEntry pinned ? pinned : null;
	}

	// Vanilla places the scrollbar further away from the entries, which would be off the screen here
	@Override
	protected int scrollBarX() {
		return this.getRowRight() + SCROLLBAR_GAP;
	}

	// The servers behind an opened menu should not react to the mouse
	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return !((ServerMenuHolder) this.screen).bws$isMenuOpen() && super.isMouseOver(mouseX, mouseY);
	}
}
