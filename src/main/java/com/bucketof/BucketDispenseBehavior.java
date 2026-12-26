package com.bucketof;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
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
public final class BucketDispenseBehavior implements DispenseItemBehavior {
	public static final BucketDispenseBehavior INSTANCE = new BucketDispenseBehavior();

	private DispenseItemBehavior vanillaBucket;

	private BucketDispenseBehavior() {
	}

	public void setVanilla(DispenseItemBehavior behavior) {
		this.vanillaBucket = behavior;
	}

	@Override
	public ItemStack dispense(BlockSource source, ItemStack stack) {
		if (stack.getItem() != Items.BUCKET) {
			return stack;
		}

		Config config = Config.get();
		ServerLevel level = source.level();
		var facing = source.state().getValue(DispenserBlock.FACING);
		BlockPos front = source.pos().relative(facing);

		CompoundTag tag = BucketMob.readValidTag(stack);

		if (tag != null) {
			if (!config.dispensers.enabled) {
				// Keep the filled bucket in the dispenser.
				return stack;
			}

			String id = BucketMob.entityId(tag);

			if (BucketMob.isBlockedId(id) || config.isIdInList(config.dispensers.blacklist, id)) {
				return stack;
			}

			Entity mob = BucketMob.load(level, tag, front, facing.toYRot());

			if (mob == null) {
				BucketMob.wipeInvalid(stack);
				return stack;
			}

			if (!(mob instanceof LivingEntity) || BucketMob.isBlocked(mob.getType())) {
				mob.discard();
				return stack;
			}

			if (!level.noCollision(mob)) {
				// No free space in front. Keep the mob in the bucket.
				mob.discard();
				return stack;
			}

			if (!level.tryAddFreshEntityWithPassengers(mob)) {
				mob.discard();
				return stack;
			}

			return new ItemStack(Items.BUCKET);
		}

		// Empty bucket: try to pick up a mob in front of the dispenser.
		if (config.dispensers.enabled) {
			Entity target = BucketMob.findPickupTarget(level, front, config.dispensers.blacklist);

			if (target != null) {
				ItemStack filled = BucketMob.capture(level, target, config.dispensers.blacklist);

				if (filled != null) {
					if (stack.getCount() > 1) {
						stack.shrink(1);
						DefaultDispenseItemBehavior.spawnItem(level, filled, 6, facing, DispenserBlock.getDispensePosition(source));
						return stack;
					}

					return filled;
				}
			}
		}

		// No mob picked up. Let the vanilla bucket behavior run.
		if (vanillaBucket != null) {
			return vanillaBucket.dispense(source, stack);
		}

		return stack;
	}
}
