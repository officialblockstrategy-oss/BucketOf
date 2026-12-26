package com.bucketof;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Lets a dispenser place a mob from a filled bucket, and pick up a mob in front of it
 * with an empty bucket. Controlled by the config file.
 */
public final class BucketDispenseBehavior implements DispenseBehavior {
	public static final BucketDispenseBehavior INSTANCE = new BucketDispenseBehavior();

	private BucketDispenseBehavior() {
	}

	@Override
	public DispenseResult execute(BlockSource source, ItemStack stack) {
		if (stack.getItem() != Items.BUCKET) {
			return DispenseResult.failure();
		}

		Config config = Config.get();
		ServerLevel level = source.level();
		var facing = source.state().getValue(DispenserBlock.FACING);
		BlockPos front = source.pos().relative(facing);

		CompoundTag tag = BucketMob.readValidTag(stack);

		if (tag != null) {
			if (!config.dispensers.enabled) {
				// Keep the filled bucket in the dispenser. Do not let vanilla bucket behavior touch it.
				return DispenseResult.stoppingFailure();
			}

			String id = BucketMob.entityId(tag);

			if (BucketMob.isBlockedId(id) || config.isIdInList(config.dispensers.blacklist, id)) {
				return DispenseResult.stoppingFailure();
			}

			Entity mob = BucketMob.load(level, tag, front, facing.toYRot());

			if (mob == null) {
				BucketMob.wipeInvalid(stack);
				return DispenseResult.failure();
			}

			if (!(mob instanceof LivingEntity) || BucketMob.isBlocked(mob.getType())) {
				mob.discard();
				return DispenseResult.stoppingFailure();
			}

			if (!level.noCollision(mob)) {
				// No free space in front. Keep the mob in the bucket.
				mob.discard();
				return DispenseResult.stoppingFailure();
			}

			if (!level.tryAddFreshEntityWithPassengers(mob)) {
				mob.discard();
				return DispenseResult.stoppingFailure();
			}

			return DispenseResult.success(new ItemStack(Items.BUCKET));
		}

		// Empty bucket: try to pick up a mob in front of the dispenser.
		if (!config.dispensers.enabled) {
			return DispenseResult.failure();
		}

		Entity target = BucketMob.findPickupTarget(level, front, config.dispensers.blacklist);

		if (target == null) {
			return DispenseResult.failure();
		}

		ItemStack filled = BucketMob.capture(level, target, config.dispensers.blacklist);

		if (filled == null) {
			return DispenseResult.failure();
		}

		return DispenseBehavior.consumeWithRemainder(source, stack, filled);
	}

	@Override
	public MapCodec<? extends DispenseBehavior> codec() {
		return MapCodec.unit(this);
	}
}
