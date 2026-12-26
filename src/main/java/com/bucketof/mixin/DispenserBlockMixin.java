package com.bucketof.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.bucketof.BucketDispenseBehavior;

import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
	@Inject(method = "getDispenseMethods", at = @At("RETURN"), cancellable = true)
	private void bucketof$addBucketBehavior(ServerLevel level, ItemStack stack, CallbackInfoReturnable<List<DispenseBehavior>> cir) {
		if (stack.getItem() != Items.BUCKET) {
			return;
		}

		List<DispenseBehavior> behaviors = new ArrayList<>(cir.getReturnValue());
		behaviors.add(0, BucketDispenseBehavior.INSTANCE);
		cir.setReturnValue(behaviors);
	}
}
