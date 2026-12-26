package com.bucketof;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Stores and restores one mob inside a vanilla bucket.
 *
 * <p>A filled bucket is a normal bucket item with these components:
 * custom data (the saved mob NBT), item name ("Bucket of ...")
 * and the glint override.
 */
public final class BucketMob {
	/** Key inside the item's custom data compound that holds the mob NBT. */
	private static final String KEY = "bucketof";

	/** Entity tag on a dragon placed from a bucket. Keeps it plain and drops no dragon XP. */
	public static final String PLACED_DRAGON_TAG = "bucketof:placed_dragon";

	/** Mob IDs this player has caught by hand. Saved on the player and kept after death. */
	public static final AttachmentType<Set<String>> CAUGHT_MOBS = AttachmentRegistry.<Set<String>>builder()
			.persistent(Codec.STRING.listOf().xmap(LinkedHashSet::new, ArrayList::new))
			.copyOnDeath()
			.buildAndRegister(Identifier.fromNamespaceAndPath("bucketof", "caught_mobs"));

	/** Living mobs that cannot be caught in normal survival play, so they do not count. */
	private static final Set<String> ALL_MOBS_EXCLUDED = Set.of(
			"minecraft:player",
			"minecraft:giant",
			"minecraft:illusioner",
			"minecraft:mannequin"
	);

	private static volatile Set<String> allMobIds;

	private BucketMob() {
	}

	public static boolean isBlocked(EntityType<?> type) {
		return Config.get().isIdInList(Config.get().bucketing.blacklist, typeId(type));
	}

	public static boolean isBlockedId(String id) {
		return Config.get().isIdInList(Config.get().bucketing.blacklist, id);
	}

	public static String typeId(EntityType<?> type) {
		return EntityType.getKey(type).toString();
	}

	public static String entityId(CompoundTag tag) {
		return tag.getStringOr("id", "");
	}

	/**
	 * Returns the mob to pick up. For a stack of riders (like a chicken jockey),
	 * the root mob is returned so the whole stack is saved together.
	 */
	public static Entity pickupTarget(Entity clicked) {
		if (clicked instanceof EnderDragonPart part) {
			clicked = part.parentMob;
		}

		Entity root = clicked.getRootVehicle();
		return root instanceof LivingEntity ? root : clicked;
	}

	/** Reads the saved mob tag from the bucket root, or null when it is missing. */
	@Nullable
	private static CompoundTag extractTag(CompoundTag root) {
		Tag stored = root.get(KEY);

		if (stored instanceof CompoundTag compound) {
			return compound.copy();
		}

		if (stored instanceof ListTag list) {
			// Old format: a stack of mob tags. Use the first mob.
			for (int i = 0; i < list.size(); i++) {
				Optional<CompoundTag> entry = list.getCompound(i);

				if (entry.isPresent()) {
					return entry.get().copy();
				}
			}
		}

		return null;
	}

	/** The saved mob tag in the bucket, or null when the bucket is empty. */
	@Nullable
	public static CompoundTag storedTag(ItemStack stack) {
		if (stack.getItem() != Items.BUCKET || stack.isEmpty()) {
			return null;
		}

		CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);

		if (data.isEmpty()) {
			return null;
		}

		CompoundTag root = data.copyTag();

		if (!root.contains(KEY)) {
			return null;
		}

		return extractTag(root);
	}

	public static boolean isFilled(ItemStack stack) {
		return storedTag(stack) != null;
	}

	/** Reads the saved mob tag without changing the stack. Returns null for unknown mob types. */
	@Nullable
	public static CompoundTag storedValidTag(ItemStack stack) {
		CompoundTag tag = storedTag(stack);
		return tag != null && isKnownEntity(tag) ? tag : null;
	}

	/**
	 * Reads the saved mob tag and clears the bucket when the mob type is gone.
	 * Returns null for a plain bucket or a bucket that was just cleared.
	 */
	@Nullable
	public static CompoundTag readValidTag(ItemStack stack) {
		if (stack.getItem() != Items.BUCKET || stack.isEmpty()) {
			return null;
		}

		CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);

		if (data.isEmpty()) {
			return null;
		}

		CompoundTag root = data.copyTag();

		if (!root.contains(KEY)) {
			return null;
		}

		CompoundTag tag = extractTag(root);

		if (tag != null && isKnownEntity(tag)) {
			return tag;
		}

		clearFilled(stack);
		return null;
	}

	public static boolean isKnownEntity(CompoundTag tag) {
		String id = entityId(tag);
		Identifier identifier = Identifier.tryParse(id);

		return identifier != null && BuiltInRegistries.ENTITY_TYPE.getOptional(identifier).isPresent();
	}

	private static void clearFilled(ItemStack stack) {
		stack.remove(DataComponents.CUSTOM_DATA);
		stack.remove(DataComponents.ITEM_NAME);
		stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		stack.remove(DataComponents.MAX_STACK_SIZE);
	}

	/** If the mob type is gone, clears the bucket back to a plain bucket. */
	public static void wipeInvalid(ItemStack stack) {
		readValidTag(stack);
	}

	/**
	 * Cleans old stacked buckets: keeps one mob, sets the count to one and removes
	 * the raised max stack size. Returns true when the stack changed.
	 */
	public static boolean normalize(ItemStack stack) {
		if (stack.getItem() != Items.BUCKET || stack.isEmpty()) {
			return false;
		}

		CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);

		if (data.isEmpty()) {
			return false;
		}

		CompoundTag root = data.copyTag();
		Tag raw = root.get(KEY);

		if (raw == null) {
			return false;
		}

		boolean changed = false;
		CompoundTag tag = extractTag(root);

		if (tag != null && !(raw instanceof CompoundTag)) {
			writeTag(stack, tag);
			changed = true;
		}

		if (stack.getCount() > 1) {
			stack.setCount(1);
			changed = true;
		}

		if (stack.has(DataComponents.MAX_STACK_SIZE)) {
			stack.remove(DataComponents.MAX_STACK_SIZE);
			changed = true;
		}

		return changed;
	}

	private static void writeTag(ItemStack stack, CompoundTag tag) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(KEY, tag.copy()));
	}

	/** Saves the mob (and its passengers) to NBT. Returns null if the mob cannot be saved. */
	@Nullable
	public static CompoundTag save(ServerLevel level, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());

		if (!entity.save(output)) {
			return null;
		}

		return output.buildResult();
	}

	/** Builds the "Bucket of <mob>" item stack from the saved NBT. */
	public static ItemStack createFilledBucket(CompoundTag entityTag, Entity entity) {
		ItemStack stack = new ItemStack(Items.BUCKET);
		writeTag(stack, entityTag);
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		stack.set(DataComponents.ITEM_NAME, bucketName(entity));
		stack.set(DataComponents.MAX_STACK_SIZE, 1);
		return stack;
	}

	private static Component bucketName(Entity entity) {
		Component customName = entity.getCustomName();
		Component mobName = customName != null ? customName : entity.getType().getDescription();
		return Component.translatable("item.bucketof.filled", mobName);
	}

	/**
	 * Captures a mob into a new filled bucket stack of one.
	 * Returns null when the mob cannot be bucketed.
	 */
	@Nullable
	public static ItemStack capture(ServerLevel level, Entity target, @Nullable List<String> extraBlacklist) {
		if (!canCapture(level, target, extraBlacklist)) {
			return null;
		}

		EnderDragonFight fight = target instanceof EnderDragon dragon ? fightOf(level, dragon) : null;
		CompoundTag tag = save(level, target);

		if (tag == null) {
			return null;
		}

		if (target.isPassenger()) {
			target.stopRiding();
		}

		if (target instanceof Leashable leashable && leashable.isLeashed()) {
			leashable.dropLeash();
		}

		ItemStack filled = createFilledBucket(tag, target);

		// Remove the mob and everything riding it. Removing the dragon also removes its hitbox parts.
		for (Entity part : target.getPassengersAndSelf().toList()) {
			part.discard();
		}

		// The fight dragon is gone. End the fight the same way a kill does, so the player is not trapped.
		if (fight != null) {
			fight.setDragonKilled((EnderDragon) target);
		}

		return filled;
	}

	/** Shared check for the player and dispenser pickup paths. */
	private static boolean canCapture(ServerLevel level, Entity target, @Nullable List<String> extraBlacklist) {
		if (!(target instanceof LivingEntity) || target instanceof Player || !target.isAlive() || isBlocked(target.getType())) {
			return false;
		}

		if (extraBlacklist != null && Config.get().isIdInList(extraBlacklist, typeId(target.getType()))) {
			return false;
		}

		if (target instanceof EnderDragon dragon && isDying(dragon)) {
			return false;
		}

		return true;
	}

	/** True while the dragon is in its death animation. Such a dragon cannot be bucketed. */
	private static boolean isDying(EnderDragon dragon) {
		if (dragon.dragonDeathTime > 0) {
			return true;
		}

		return dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
	}

	/** Finds a mob that can be picked up in the given block area. */
	@Nullable
	public static Entity findPickupTarget(ServerLevel level, BlockPos pos, @Nullable List<String> extraBlacklist) {
		List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos),
				entity -> !(entity instanceof Player));

		for (LivingEntity entity : candidates) {
			Entity target = pickupTarget(entity);

			if (canCapture(level, target, extraBlacklist)) {
				return target;
			}
		}

		return null;
	}

	public static boolean isBlockedByHopper(ItemStack stack) {
		CompoundTag tag = storedValidTag(stack);

		if (tag == null) {
			return false;
		}

		Config config = Config.get();

		if (!config.hoppers.enabled) {
			return true;
		}

		return config.isIdInList(config.hoppers.blacklist, entityId(tag));
	}

	/**
	 * Clears saved links to the old world before the mob is placed again.
	 * Leashes, bee homes, creaking homes, vex bounds and allay listeners point
	 * at things that may be far away or gone.
	 */
	private static void sanitizeForPlacement(CompoundTag tag) {
		tag.remove("leash");
		tag.remove("Leash");
		String id = entityId(tag);

		if ("minecraft:bee".equals(id)) {
			tag.remove("hive_pos");
			tag.remove("flower_pos");
		} else if ("minecraft:creaking".equals(id) || "minecraft:creaking_transient".equals(id)) {
			tag.remove("home_pos");
		} else if ("minecraft:vex".equals(id)) {
			tag.remove("bound_pos");
			tag.remove("owner");
		} else if ("minecraft:allay".equals(id) || "minecraft:warden".equals(id)) {
			tag.remove("listener");
		} else if ("minecraft:turtle".equals(id)) {
			tag.remove("home_pos");
		} else if ("minecraft:phantom".equals(id)) {
			tag.remove("anchor_pos");
		} else if ("minecraft:wandering_trader".equals(id)) {
			tag.remove("wander_target");
		} else if (isRaider(id)) {
			tag.remove("patrol_target");
			tag.remove("RaidId");
		}

		Optional<ListTag> passengers = tag.getList("Passengers");

		if (passengers.isPresent()) {
			ListTag list = passengers.get();

			for (int i = 0; i < list.size(); i++) {
				Optional<CompoundTag> passenger = list.getCompound(i);
				passenger.ifPresent(BucketMob::sanitizeForPlacement);
			}
		}
	}

	private static boolean isRaider(String id) {
		return switch (id) {
			case "minecraft:pillager", "minecraft:vindicator", "minecraft:evoker", "minecraft:illusioner", "minecraft:ravager", "minecraft:witch" -> true;
			default -> false;
		};
	}

	private static void stripUuids(CompoundTag tag) {
		tag.remove("UUID");
		Optional<ListTag> passengers = tag.getList("Passengers");

		if (passengers.isPresent()) {
			ListTag oldList = passengers.get();
			ListTag newList = new ListTag();

			for (int i = 0; i < oldList.size(); i++) {
				Optional<CompoundTag> passenger = oldList.getCompound(i);

				if (passenger.isPresent()) {
					CompoundTag copy = passenger.get().copy();
					stripUuids(copy);
					newList.add(copy);
				}
			}

			tag.put("Passengers", newList);
		}
	}

	/**
	 * Returns the End fight when the dragon is its current dragon, or null otherwise.
	 * A dragon placed from a bucket has a new UUID, so it never matches.
	 */
	@Nullable
	private static EnderDragonFight fightOf(ServerLevel level, EnderDragon dragon) {
		EnderDragonFight fight = level.getDragonFight();

		if (fight == null) {
			return null;
		}

		UUID dragonId = fight.dragonUUID();
		return dragonId != null && dragonId.equals(dragon.getUUID()) ? fight : null;
	}

	/**
	 * Gives the secret advancements for a mob caught by hand: the boss advancements and
	 * the one for catching every mob type.
	 */
	public static void awardCaptureAdvancement(ServerLevel level, ServerPlayer player, Entity target) {
		if (target instanceof EnderDragon) {
			award(level, player, "capturing_the_end", "captured_dragon");
		} else if (target instanceof WitherBoss) {
			award(level, player, "capturing_the_wither", "captured_mob");
		} else if (target instanceof Warden) {
			award(level, player, "capturing_the_warden", "captured_mob");
		}

		if (recordCaught(player, target) && allMobsCaught(player)) {
			award(level, player, "capturing_all_mobs", "captured_all");
		}
	}

	private static void award(ServerLevel level, ServerPlayer player, String path, String criterion) {
		AdvancementHolder advancement = level.getServer().getAdvancements()
				.get(Identifier.fromNamespaceAndPath("bucketof", path));

		if (advancement != null) {
			player.getAdvancements().award(advancement, criterion);
		}
	}

	/** Records the mob ID on the player. Returns true when it is a new mob type. */
	private static boolean recordCaught(ServerPlayer player, Entity target) {
		String id = typeId(target.getType());

		if (!allMobIds().contains(id)) {
			return false;
		}

		Set<String> caught = player.getAttached(CAUGHT_MOBS);

		if (caught == null) {
			caught = new LinkedHashSet<>();
			player.setAttached(CAUGHT_MOBS, caught);
		}

		return caught.add(id);
	}

	private static boolean allMobsCaught(ServerPlayer player) {
		Set<String> caught = player.getAttached(CAUGHT_MOBS);
		return caught != null && caught.containsAll(allMobIds());
	}

	/** Every living mob type that can be caught in normal survival play. Variants count as one type. */
	private static Set<String> allMobIds() {
		Set<String> ids = allMobIds;

		if (ids == null) {
			synchronized (BucketMob.class) {
				ids = allMobIds;

				if (ids == null) {
					Set<String> found = new LinkedHashSet<>();

					for (Identifier key : BuiltInRegistries.ENTITY_TYPE.keySet()) {
						EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);

						if (type == null || !LivingEntity.class.isAssignableFrom(type.getBaseClass())) {
							continue;
						}

						String id = typeId(type);

						if (!ALL_MOBS_EXCLUDED.contains(id)) {
							found.add(id);
						}
					}

					ids = found;
					allMobIds = ids;
				}
			}
		}

		return ids;
	}

	/**
	 * Recreates the mob from NBT at the given block position, facing the given yaw.
	 * Returns null if the NBT cannot be loaded.
	 */
	@Nullable
	public static Entity load(ServerLevel level, CompoundTag entityTag, BlockPos pos, float yaw) {
		CompoundTag tag = entityTag.copy();
		stripUuids(tag);
		sanitizeForPlacement(tag);

		ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag);
		double x = pos.getX() + 0.5;
		double y = pos.getY();
		double z = pos.getZ() + 0.5;

		EntityProcessor place = entity -> {
			entity.setUUID(UUID.randomUUID());
			entity.snapTo(x, y, z, yaw, 0.0F);
			entity.setDeltaMovement(0.0, 0.0, 0.0);
			return entity;
		};

		Entity loaded = EntityType.loadEntityRecursive(input, level, EntitySpawnReason.BUCKET, place);

		if (loaded != null) {
			// Make sure the whole rider stack has no shared UUIDs.
			for (Entity part : loaded.getPassengersAndSelf().toList()) {
				part.setUUID(UUID.randomUUID());

				if (part instanceof EnderDragon dragon) {
					dragon.addTag(PLACED_DRAGON_TAG);
				}
			}
		}

		return loaded;
	}
}
