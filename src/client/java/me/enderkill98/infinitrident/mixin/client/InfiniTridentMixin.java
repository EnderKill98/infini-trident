package me.enderkill98.infinitrident.mixin.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class InfiniTridentMixin {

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
	}

	@Inject(method = "stopUsingItem", at = @At("RETURN"))
	public void stopUsingItemReturn(PlayerEntity player, CallbackInfo info) {
		if(swapBackToButton == null) return;
		client.interactionManager.clickSlot(0, 3, swapBackToButton, SlotActionType.SWAP, client.player);
		swapBackToButton = null;
	}
}