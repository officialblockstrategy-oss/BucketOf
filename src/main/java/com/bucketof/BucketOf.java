package com.bucketof;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class BucketOf implements ModInitializer {
	public static final String MOD_ID = "bucketof";

	@Override
	public void onInitialize() {
		// Create the config file on first start.
		Config.get();

		// Add bucket dispenser behavior while keeping vanilla bucket behavior as fallback.
		DispenseItemBehavior vanillaBucket = DispenserBlock.DISPENSER_REGISTRY.get(Items.BUCKET);
		BucketDispenseBehavior.INSTANCE.setVanilla(vanillaBucket);
		DispenserBlock.registerBehavior(Items.BUCKET, BucketDispenseBehavior.INSTANCE);

		// Shift-click a mob with an empty bucket to pick it up.
		UseEntityCallback.EVENT.register(BucketOf::onUseEntity);
		// Shift-click the ground with a filled bucket to put the mob back.
		UseBlockCallback.EVENT.register(BucketOf::onUseBlock);
		// A filled bucket must never scoop water, lava or powder snow.
		UseItemCallback.EVENT.register(BucketOf::onUseItem);
		// Clean old or broken buckets once when a player joins.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> cleanInventory(handler.player));
	}

	private static void cleanInventory(ServerPlayer player) {
		Inventory inventory = player.getInventory();

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);

			if (stack.getItem() == Items.BUCKET) {
				BucketMob.wipeInvalid(stack);
				BucketMob.normalize(stack);
			}
		}

		player.inventoryMenu.broadcastChanges();
	}

	private static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hitResult) {
		if (level.isClientSide() || player.isSpectator() || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}

		ItemStack stack = player.getItemInHand(hand);

		if (stack.getItem() != Items.BUCKET || BucketMob.readValidTag(stack) != null) {
			return InteractionResult.PASS;
		}

		Entity target = BucketMob.pickupTarget(entity);

		if (!(target instanceof LivingEntity) || target instanceof Player) {
			return InteractionResult.PASS;
		}

		double x = target.getX();
		double y = target.getY();
		double z = target.getZ();

		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.PASS;
		}

		ItemStack filled = BucketMob.capture(serverLevel, target, null);

		if (filled == null) {
			return InteractionResult.PASS;
		}

		if (player instanceof ServerPlayer serverPlayer) {
			BucketMob.awardCaptureAdvancement(serverLevel, serverPlayer, target);
		}

		if (stack.getCount() == 1) {
			player.setItemInHand(hand, filled);
		} else {
			stack.shrink(1);

			if (!player.getInventory().add(filled)) {
				player.drop(filled, false);
			}
		}

		serverLevel.playSound(null, x, y, z, SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		if (player.isSpectator() || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}

		ItemStack stack = player.getItemInHand(hand);

		if (stack.getItem() != Items.BUCKET) {
			return InteractionResult.PASS;
		}

		if (level.isClientSide()) {
			// The client cannot check the mob registry. Report success only for a filled-looking bucket.
			if (BucketMob.isFilled(stack)) {
				return InteractionResult.SUCCESS;
			}

			return InteractionResult.PASS;
		}

		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer)) {
			return InteractionResult.PASS;
		}

		CompoundTag tag = BucketMob.readValidTag(stack);

		if (tag == null) {
			return InteractionResult.PASS;
		}

		BlockPos pos = hitResult.getBlockPos().relative(hitResult.getDirection());
		Entity mob = BucketMob.load(serverLevel, tag, pos, player.getYRot());

		if (mob == null) {
			// The mob type is gone. Turn this bucket into a plain bucket.
			BucketMob.wipeInvalid(stack);
			return InteractionResult.PASS;
		}

		if (!(mob instanceof LivingEntity) || BucketMob.isBlocked(mob.getType())) {
			mob.discard();
			return InteractionResult.PASS;
		}

		if (!serverLevel.tryAddFreshEntityWithPassengers(mob)) {
			mob.discard();
			return InteractionResult.PASS;
		}

		if (stack.getCount() > 1) {
			stack.shrink(1);
		} else {
			player.setItemInHand(hand, new ItemStack(Items.BUCKET));
		}

		serverLevel.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
		if (player.isSpectator()) {
			return InteractionResultHolder.pass(player.getItemInHand(hand));
		}

		ItemStack stack = player.getItemInHand(hand);

		if (stack.getItem() != Items.BUCKET) {
			return InteractionResultHolder.pass(stack);
		}

		if (level.isClientSide()) {
			return BucketMob.isFilled(stack) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
		}

		// Cancel the vanilla bucket use, so the mob is not lost.
		return BucketMob.readValidTag(stack) != null ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
	}
}
