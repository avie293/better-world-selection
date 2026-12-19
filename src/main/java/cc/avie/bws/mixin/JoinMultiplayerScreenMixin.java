package cc.avie.bws.mixin;

import java.util.ArrayList;
import java.util.List;

import cc.avie.bws.compat.essential.EssentialTabs;
import cc.avie.bws.group.GroupedServer;
import cc.avie.bws.gui.DirectConnectionButton;
import cc.avie.bws.gui.DropdownMenu;
import cc.avie.bws.gui.GroupedServerList;
import cc.avie.bws.gui.ServerMenuHolder;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JoinMultiplayerScreen.class)
public abstract class JoinMultiplayerScreenMixin extends Screen implements ServerMenuHolder {
	@Unique
	private static final String ADD_CHILD = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;";

	// Same space to the side of the screen as the servers
	@Unique
	private static final int SIDE_MARGIN = 10;

	@Shadow
	@Final
	private HeaderAndFooterLayout layout;

	@Shadow
	@Final
	private ServerStatusPinger pinger;

	@Shadow
	protected ServerSelectionList serverSelectionList;

	@Shadow
	private ServerList servers;

	@Shadow
	private Button editButton;

	@Shadow
	private Button deleteButton;

	// Not visible, only used for its action
	@Unique
	private Button addButton;

	// Not visible, only used for its action
	@Unique
	private Button directConnectionButton;

	// Replaces the vanilla button, null until the screen is opened
	@Unique
	private DirectConnectionButton directConnectionBox;

	// The opened menu, null if there is none
	@Unique
	private DropdownMenu menu;

	private JoinMultiplayerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("HEAD"))
	private void makeFooterSmaller(CallbackInfo ci) {
		this.layout.setFooterHeight(HeaderAndFooterLayout.DEFAULT_HEADER_AND_FOOTER_HEIGHT);
	}

	// Vanilla adds: first row, second row, join, direct connection, add, edit, delete, refresh, back.
	// The server options are in the server menu, servers are added in the list and the direct connection is in the corner,
	// so their buttons and the first row are left out. Vanilla still creates the buttons, their actions are used.
	@WrapOperation(
		method = "init",
		at = {
			@At(value = "INVOKE", target = ADD_CHILD, ordinal = 0),
			@At(value = "INVOKE", target = ADD_CHILD, ordinal = 2),
			@At(value = "INVOKE", target = ADD_CHILD, ordinal = 5),
			@At(value = "INVOKE", target = ADD_CHILD, ordinal = 6)
		}
	)
	private LayoutElement leaveOut(LinearLayout parent, LayoutElement element, Operation<LayoutElement> original) {
		return element;
	}

	@WrapOperation(method = "init", at = @At(value = "INVOKE", target = ADD_CHILD, ordinal = 4))
	private LayoutElement leaveOutAddButton(LinearLayout parent, LayoutElement element, Operation<LayoutElement> original) {
		this.addButton = (Button) element;
		return element;
	}

	@WrapOperation(method = "init", at = @At(value = "INVOKE", target = ADD_CHILD, ordinal = 3))
	private LayoutElement leaveOutDirectConnectionButton(LinearLayout parent, LayoutElement element, Operation<LayoutElement> original) {
		this.directConnectionButton = (Button) element;
		return element;
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void addDirectConnectionBox(CallbackInfo ci) {
		this.directConnectionBox = new DirectConnectionButton(this.minecraft, this.pinger, () -> this.press(this.directConnectionButton));
		this.placeDirectConnectionBox();
		this.directConnectionBox.refresh();
		this.addRenderableWidget(this.directConnectionBox);
	}

	// Called when coming back from another screen, the last entered server could be a different one now
	@Inject(method = "added", at = @At("TAIL"))
	private void refreshDirectConnectionBox(CallbackInfo ci) {
		if (this.directConnectionBox != null) {
			this.directConnectionBox.refresh();
		}
	}

	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void moveDirectConnectionBox(CallbackInfo ci) {
		if (this.directConnectionBox != null) {
			this.placeDirectConnectionBox();
		}
	}

	// In the upper right corner, next to the title. Other mods like Essential make the header higher to add something below.
	@Unique
	private void placeDirectConnectionBox() {
		int x = this.width - SIDE_MARGIN - DirectConnectionButton.WIDTH;
		int y = (HeaderAndFooterLayout.DEFAULT_HEADER_AND_FOOTER_HEIGHT - DirectConnectionButton.HEIGHT) / 2;
		this.directConnectionBox.setPosition(x, y);
	}

	@Override
	public void bws$addServer() {
		this.press(this.addButton);
	}

	@Override
	public void bws$openMenu(ServerSelectionList.Entry entry) {
		// Selecting a partly hidden server scrolls the list, this has to happen before the menu gets its position
		this.serverSelectionList.setSelected(entry);

		List<DropdownMenu.Item> items = new ArrayList<>();
		String join = EssentialTabs.isFriendsTabOpen() ? "better-world-selection.friends.join" : "selectServer.select";
		items.add(new DropdownMenu.Item(Component.translatable(join), true, entry::join));
		// LAN worlds and the servers of friends are not saved, there is nothing to change
		if (!EssentialTabs.isCustomTabOpen() && entry instanceof ServerSelectionList.OnlineServerEntry online) {
			GroupedServer server = (GroupedServer) online.getServerData();
			items.add(DropdownMenu.Item.favorite(server.bws$isFavorite(), () -> this.toggleFavorite(server)));
			items.add(new DropdownMenu.Item(Component.translatable("selectServer.edit"), true, () -> this.pressFor(entry, this.editButton)));
			items.add(new DropdownMenu.Item(Component.translatable("selectServer.delete"), true, () -> this.pressFor(entry, this.deleteButton)));
		}
		this.menu = new DropdownMenu(this.font, items, entry, this.height);
	}

	@Override
	public boolean bws$isMenuOpen() {
		return this.menu != null;
	}

	@Unique
	private void toggleFavorite(GroupedServer server) {
		server.bws$setFavorite(!server.bws$isFavorite());
		this.servers.save();
		((GroupedServerList) this.serverSelectionList).bws$regroup();
	}

	// The vanilla buttons use the selected server
	@Unique
	private void pressFor(ServerSelectionList.Entry entry, Button button) {
		this.serverSelectionList.setSelected(entry);
		this.press(button);
	}

	@Unique
	private void press(Button button) {
		button.onPress(new MouseButtonInfo(0, 0));
	}

	// Waits for the menu to close, its server could move away otherwise
	@Inject(method = "tick", at = @At("TAIL"))
	private void updateGroups(CallbackInfo ci) {
		if (this.serverSelectionList != null && this.menu == null && !EssentialTabs.isCustomTabOpen()) {
			((GroupedServerList) this.serverSelectionList).bws$updateGroups();
		}
	}

	// The menu would be at the wrong position after resizing the window
	@Inject(method = "repositionElements", at = @At("HEAD"))
	private void closeMenuOnResize(CallbackInfo ci) {
		this.menu = null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (this.menu != null) {
			// Draws the menu on top of everything else
			graphics.nextStratum();
			this.menu.draw(graphics);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.menu == null) {
			return super.mouseClicked(event, doubleClick);
		}
		if (this.menu.click(event)) {
			this.menu = null;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.menu = null;
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void closeMenuOnKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (this.menu != null) {
			this.menu = null;
			if (event.isEscape()) {
				cir.setReturnValue(true);
			}
		}
	}
}
