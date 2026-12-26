package com.bucketof.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bucketof.BucketMob;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Lithium replaces the vanilla hopper item transfer with HopperHelper.tryMoveSingleItem.
 * Block blacklisted buckets there too. Skipped when Lithium is not installed.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.hopper.HopperHelper")
public abstract class LithiumHopperHelperMixin {
	@Inject(method = "tryMoveSingleItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true, require = 0)
	private static void bucketof$blockBlacklistedBucket(Container dest, ItemStack stack, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (BucketMob.isBlockedByHopper(stack)) {
			cir.setReturnValue(false);
		}
	}
}
