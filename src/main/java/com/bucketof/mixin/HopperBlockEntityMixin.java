package com.bucketof.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bucketof.BucketMob;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {
	@Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
	private static void bucketof$blockContainerTransfer(Container dest, Container src, ItemStack stack, Direction direction, CallbackInfoReturnable<ItemStack> cir) {
		if (BucketMob.isBlockedByHopper(stack)) {
			cir.setReturnValue(stack);
		}
	}

	@Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z", at = @At("HEAD"), cancellable = true)
	private static void bucketof$blockEntityPickup(Container container, ItemEntity itemEntity, CallbackInfoReturnable<Boolean> cir) {
		if (itemEntity != null && BucketMob.isBlockedByHopper(itemEntity.getItem())) {
			cir.setReturnValue(false);
		}
	}
}
