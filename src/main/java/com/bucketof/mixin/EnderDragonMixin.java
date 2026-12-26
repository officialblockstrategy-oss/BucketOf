package com.bucketof.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.bucketof.BucketMob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;

/**
 * Stops a dragon placed from a bucket from dropping dragon XP.
 * The dragon XP is given once, or not at all, to avoid a capture and kill loop.
 */
@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {
	@Redirect(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
	private void bucketof$skipPlacedDragonXp(ServerLevel level, Vec3 pos, int amount) {
		EnderDragon self = (EnderDragon) (Object) this;

		if (self.entityTags().contains(BucketMob.PLACED_DRAGON_TAG)) {
			return;
		}

		ExperienceOrb.award(level, pos, amount);
	}
}
