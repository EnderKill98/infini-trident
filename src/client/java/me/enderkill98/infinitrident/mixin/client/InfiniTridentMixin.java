package me.enderkill98.infinitrident.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class InfiniTridentMixin {
	@Unique private static final Logger LOGGER = LoggerFactory.getLogger("InfiniTrident");

	@Shadow @Final private MinecraftClient client;

	@Unique private @Nullable Integer swapBackToButton = null;

	@Inject(method = "stopUsingItem", at = @At("HEAD"))
	public void stopUsingItemHead(PlayerEntity player, CallbackInfo info) {
		if(client.player == null) return;
		if(client.player.getActiveItem().getItem() != Items.TRIDENT) return; // Not letting go of a trident
		if(client.player.currentScreenHandler.syncId != 0) return; // Some other inventory is open

		Hand interactingHand = client.player.getOffHandStack().equals(client.player.getActiveItem()) ? Hand.OFF_HAND : Hand.MAIN_HAND;
		int tridentSlotButton = interactingHand == Hand.MAIN_HAND ? client.player.getInventory().selectedSlot : 45 /*Offhand*/;

		//client.player.networkHandler.sendPacket(new ClickSlotC2SPacket(0, 0, Mod.INSTANCE.tridentDupe.otherSlotId, tridentSlotButton, SlotActionType.SWAP, ItemStack.EMPTY, Int2ObjectMaps.emptyMap()));
		client.interactionManager.clickSlot(0, 3, tridentSlotButton, SlotActionType.SWAP, client.player); // Doesn't matter if packet or this
		swapBackToButton = tridentSlotButton;
		LOGGER.info("Duped trident on release in " + (interactingHand == Hand.MAIN_HAND ? "main hand (hotbar slot " + tridentSlotButton + ")" : "off hand"));
	}

	@Unique private int toWindowSlot(int slot) {
		return slot < 9 ? 36 + slot : slot;
	}

	@Inject(method = "stopUsingItem", at = @At("RETURN"))
	public void stopUsingItemReturn(PlayerEntity player, CallbackInfo info) {
		if(swapBackToButton == null) return;

		// Cheddar!
		client.player.networkHandler.getConnection().send(new CloseHandledScreenC2SPacket(0));

		// Find slot that item was likely moved to
		int nextFreeSlot = -1;
		for (int i = 0; i < 9*4; i++) {
			if (client.player.getInventory().getStack(i).isEmpty()) {
				nextFreeSlot = i;
				break;
			}
		}

		if (nextFreeSlot != -1) {
			//client.player.networkHandler.sendPacket(new ClickSlotC2SPacket(0, 0, toWindowSlot(nextFreeSlot), 0, SlotActionType.PICKUP, ItemStack.EMPTY, Int2ObjectMaps.emptyMap()));
			//client.player.networkHandler.sendPacket(new ClickSlotC2SPacket(0, 0, toWindowSlot(swapBackToButton == null ? nextFreeSlot : swapBackToButton), 0, SlotActionType.PICKUP, ItemStack.EMPTY, Int2ObjectMaps.emptyMap()));
			client.interactionManager.clickSlot(0, toWindowSlot(nextFreeSlot), 0, SlotActionType.PICKUP, client.player); // Doesn't matter if packet or this
			client.interactionManager.clickSlot(0, toWindowSlot(swapBackToButton == null ? nextFreeSlot : swapBackToButton), 0, SlotActionType.PICKUP, client.player); // Doesn't matter if packet or this
			LOGGER.info("Moved duped trident back to original slot");
		}
		swapBackToButton = null;
	}
}