package cc.avie.bws.mixin;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import cc.avie.bws.compat.essential.EssentialTabs;
import cc.avie.bws.group.EntryGroup;
import cc.avie.bws.group.GroupedServer;
import cc.avie.bws.gui.AddServerEntry;
import cc.avie.bws.gui.GroupHeader;
import cc.avie.bws.gui.SmoothScroll;
import cc.avie.bws.gui.StickyHeader;
import cc.avie.bws.gui.GroupedServerList;
import cc.avie.bws.gui.ServerGroupHeader;
import cc.avie.bws.gui.ServerMenuHolder;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Mostly the same changes as in WorldSelectionListMixin
@Mixin(ServerSelectionList.class)
public abstract class ServerSelectionListMixin extends ObjectSelectionList<ServerSelectionList.Entry> implements GroupedServerList {
	// Space on both sides of the entries, the scrollbar (6 wide) has to fit into the right one
	@Unique
	private static final int SIDE_MARGIN = 10;

	@Unique
	private static final int SCROLLBAR_GAP = 2;

	@Shadow
	@Final
	private JoinMultiplayerScreen screen;

	// In the same order as the saved server list
	@Shadow
	@Final
	private List<ServerSelectionList.OnlineServerEntry> onlineServers;

	@Shadow
	private void refreshEntries() {
		throw new AssertionError();
	}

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
	private void addInGroups(ServerSelectionList list, Collection<ServerSelectionList.Entry> entries, Operation<Void> original) {
		// These servers are not saved, they can't be grouped and there is nothing to add
		if (EssentialTabs.isCustomTabOpen()) {
			original.call(list, entries);
			return;
		}

		this.clearEntries();
		this.addEntry(new AddServerEntry(this.minecraft, list, ((ServerMenuHolder) this.screen)::bws$addServer));

		for (EntryGroup group : EntryGroup.values()) {
			List<ServerSelectionList.OnlineServerEntry> servers = this.getServers(group);
			if (!servers.isEmpty()) {
				this.addEntry(new ServerGroupHeader(this.minecraft.font, group.getServerLabel()), GroupHeader.HEIGHT);
				servers.forEach(this::addEntry);
			}
		}

		// The LAN worlds stay at the end
		for (ServerSelectionList.Entry entry : entries) {
			if (!(entry instanceof ServerSelectionList.OnlineServerEntry)) {
				this.addEntry(entry);
			}
		}
	}

	@Unique
	private List<ServerSelectionList.OnlineServerEntry> getServers(EntryGroup group) {
		return this.onlineServers.stream().filter(server -> EntryGroup.of((GroupedServer) server.getServerData()) == group).toList();
	}

	@Override
	public List<ServerSelectionList.OnlineServerEntry> bws$getGroup(ServerSelectionList.OnlineServerEntry entry) {
		return this.getServers(EntryGroup.of((GroupedServer) entry.getServerData()));
	}

	@Override
	public void bws$swap(ServerSelectionList.OnlineServerEntry from, ServerSelectionList.OnlineServerEntry to) {
		int savedFrom = this.onlineServers.indexOf(from);
		int savedTo = this.onlineServers.indexOf(to);
		this.screen.getServers().swap(savedFrom, savedTo);
		Collections.swap(this.onlineServers, savedFrom, savedTo);

		this.swap(this.children().indexOf(from), this.children().indexOf(to));
		AddServerEntry pinned = this.getPinnedEntry();
		if (pinned != null) {
			this.scrollBelow(pinned, from);
		}
	}

	@Override
	public void bws$updateGroups() {
		boolean changed = false;
		for (ServerSelectionList.OnlineServerEntry entry : this.onlineServers) {
			ServerData.State state = entry.getServerData().state();
			// Servers that did not answer yet stay where they were the last time
			if (state == ServerData.State.SUCCESSFUL || state == ServerData.State.INCOMPATIBLE) {
				GroupedServer server = (GroupedServer) entry.getServerData();
				boolean incompatible = state == ServerData.State.INCOMPATIBLE;
				if (server.bws$isIncompatible() != incompatible) {
					server.bws$setIncompatible(incompatible);
					changed = true;
				}
			}
		}

		if (changed) {
			this.screen.getServers().save();
			this.bws$regroup();
		}
	}

	@Override
	public void bws$regroup() {
		double scrollAmount = this.scrollAmount();
		this.refreshEntries();
		this.setScrollAmount(scrollAmount);
	}

	@Unique
	private final SmoothScroll smoothScroll = new SmoothScroll();

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!this.isVisible() || !this.scrollable()) {
			return false;
		}
		this.smoothScroll.scroll(this, -scrollY * this.scrollRate());
		return true;
	}

	// Cuts off the servers below the pinned entry and the title of their group, so they don't show up behind them
	@Override
	protected void extractListItems(GuiGraphicsExtractor graphics) {
		this.smoothScroll.tick(this);

		AddServerEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			super.extractListItems(graphics);
			return;
		}

		this.extractItem(graphics, pinned);

		int top = pinned.getY() + pinned.getHeight();
		StickyHeader sticky = StickyHeader.find(this.children(), top);
		int visibleTop = sticky == null ? top : sticky.bottom();
		graphics.enableScissor(this.getX(), visibleTop, this.getRight(), this.getBottom());
		for (ServerSelectionList.Entry entry : this.children()) {
			if (entry != pinned && entry.getY() + entry.getHeight() > visibleTop && entry.getY() < this.getBottom()) {
				if (entry instanceof GroupHeader) {
					// Without the frame of a hovered or selected server
					entry.extractContent(graphics, false);
				} else {
					this.extractItem(graphics, entry);
				}
			}
		}
		graphics.disableScissor();

		if (sticky != null) {
			graphics.enableScissor(this.getX(), top, this.getRight(), visibleTop);
			sticky.header().extractAt(graphics, sticky.y());
			graphics.disableScissor();
		}
	}

	@Override
	public boolean bws$isOverStickyHeader(double mouseY) {
		AddServerEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			return false;
		}
		int top = pinned.getY() + pinned.getHeight();
		return mouseY >= top && mouseY < StickyHeader.visibleTop(this.children(), top);
	}

	// Vanilla only scrolls the selected server to the top of the list, where the pinned entry and the title cover it
	@Inject(method = "setSelected(Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$Entry;)V", at = @At("TAIL"))
	private void scrollBelowPinnedEntry(ServerSelectionList.Entry entry, CallbackInfo ci) {
		AddServerEntry pinned = this.getPinnedEntry();
		if (entry != null && pinned != null && entry != pinned) {
			this.scrollBelow(pinned, entry);
		}
	}

	@Unique
	private void scrollBelow(AddServerEntry pinned, ServerSelectionList.Entry entry) {
		// Room for the title of its group as well
		int title = StickyHeader.isInGroup(this.children(), entry) ? GroupHeader.HEIGHT : 0;
		int covered = pinned.getY() + pinned.getHeight() + title - entry.getY();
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
