package com.bucketof;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;

public class BucketOfClient implements ClientModInitializer {
	private static final int MAX_LINE_LENGTH = 60;

	private static final String[] COLORS = {
			"White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
			"Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"
	};

	private static final String[] AXOLOTL_VARIANTS = { "Leucistic", "Wild", "Gold", "Cyan", "Blue" };
	private static final String[] HORSE_VARIANTS = { "White", "Creamy", "Chestnut", "Brown", "Black", "Gray", "Dark Brown" };
	private static final String[] LLAMA_VARIANTS = { "Creamy", "White", "Brown", "Gray" };
	private static final String[] PARROT_VARIANTS = { "Red and Blue", "Blue", "Green", "Yellow and Blue", "Gray" };
	private static final String[] RABBIT_VARIANTS = { "Brown", "White", "Black", "White Splotched", "Gold", "Salt", "Evil" };
	private static final String[] PANDA_GENES = { "Normal", "Lazy", "Worried", "Playful", "Brown", "Weak", "Aggressive" };

	private static final List<String> EQUIPMENT_SLOTS = List.of(
			"mainhand", "offhand", "head", "chest", "legs", "feet", "body", "saddle"
	);

	private static final Set<String> CAN_USE_EQUIPMENT = Set.of(
			"minecraft:zombie", "minecraft:zombie_villager", "minecraft:husk", "minecraft:drowned",
			"minecraft:skeleton", "minecraft:stray", "minecraft:bogged", "minecraft:wither_skeleton",
			"minecraft:zombified_piglin", "minecraft:piglin", "minecraft:piglin_brute",
			"minecraft:wolf", "minecraft:horse", "minecraft:donkey", "minecraft:mule",
			"minecraft:llama", "minecraft:trader_llama", "minecraft:skeleton_horse",
			"minecraft:zombie_horse", "minecraft:camel", "minecraft:camel_husk", "minecraft:happy_ghast",
			"minecraft:fox", "minecraft:allay", "minecraft:copper_golem", "minecraft:nautilus",
			"minecraft:zombie_nautilus", "minecraft:vex", "minecraft:pillager", "minecraft:vindicator",
			"minecraft:illusioner", "minecraft:armor_stand"
	);

	public static final KeyMapping TOOLTIP_KEY = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.bucketof.tooltip", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), KeyMapping.CATEGORY_MISC)
	);

	@Override
	public void onInitializeClient() {
		Config.get();
		ItemTooltipCallback.EVENT.register(BucketOfClient::addTooltip);
	}

	private static void addTooltip(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.TooltipFlag flag, List<Component> lines) {
		if (stack.isEmpty()) {
			return;
		}

		CompoundTag tag = BucketMob.storedTag(stack);

		if (tag == null || !BucketMob.isKnownEntity(tag)) {
			return;
		}

		Config config = Config.get();

		if (!config.tooltipVisible(TOOLTIP_KEY.isDown())) {
			return;
		}

		Config.General t = config.tooltip.general;

		lines.add(Component.translatable("tooltip.bucketof.summary").withStyle(ChatFormatting.GOLD));

		String id = tag.getStringOr("id", "");

		if (t.customName) {
			String name = tag.getStringOr("CustomName", "");

			if (!name.isEmpty()) {
				addInfo(lines, label("name"), name);
			}
		}

		if (t.health) {
			addHealth(lines, tag);
		}

		if (t.age) {
			addAge(lines, tag);
		}

		if (t.villagerProfession) {
			addVillagerProfession(lines, id, tag);
		}

		if (t.equipment) {
			addEquipment(lines, id, tag);
		}

		if (t.effects) {
			addEffects(lines, tag);
		}

		if (t.inventory) {
			addInventory(lines, tag);
		}

		if (t.extraStatus) {
			addExtraStatus(lines, tag);
		}

		if (t.state) {
			addState(lines, tag);
		}

		addMobDetails(lines, id, tag, config);

		if (t.rawNbt) {
			lines.add(Component.translatable("tooltip.bucketof.nbt").withStyle(ChatFormatting.GOLD));

			for (Map.Entry<String, Tag> entry : tag.entrySet()) {
				addWrapped(lines, entry.getKey() + ": " + entry.getValue(), ChatFormatting.GRAY);
			}
		}
	}

	private static void addHealth(List<Component> lines, CompoundTag tag) {
		float health = tag.getFloatOr("Health", -1.0F);
		String maxHealth = maxHealth(tag);

		if (health >= 0.0F) {
			if (maxHealth != null) {
				addInfo(lines, label("health"), String.format(Locale.ROOT, "%.1f", health) + " / " + maxHealth);
			} else {
				addInfo(lines, label("health"), String.format(Locale.ROOT, "%.1f", health));
			}
		}
	}

	private static void addAge(List<Component> lines, CompoundTag tag) {
		boolean hasAge = tag.contains("Age") || tag.contains("IsBaby");

		if (!hasAge) {
			return;
		}

		boolean baby = tag.getIntOr("Age", 0) < 0 || tag.getBooleanOr("IsBaby", false);
		String value = baby ? (tag.getBooleanOr("AgeLocked", false) ? "Baby (growth locked)" : "Baby") : "Adult";
		addInfo(lines, label("age"), value);
	}

	private static void addVillagerProfession(List<Component> lines, String id, CompoundTag tag) {
		if (!"minecraft:villager".equals(id)) {
			return;
		}

		Optional<CompoundTag> data = tag.getCompound("VillagerData");

		if (data.isEmpty()) {
			return;
		}

		String profession = pretty(data.get().getStringOr("profession", "none"));
		addInfo(lines, label("profession"), profession.isEmpty() ? "None" : profession);
	}

	private static String variantValue(String id, CompoundTag tag) {
		List<String> parts = new ArrayList<>();
		String variant = null;

		if (tag.contains("variant")) {
			variant = pretty(tag.getStringOr("variant", ""));
		} else if (tag.contains("Variant")) {
			Tag raw = tag.get("Variant");

			if (!id.contains("tropical_fish") && !(raw instanceof CompoundTag) && !(raw instanceof ListTag)) {
				int number = tag.getIntOr("Variant", Integer.MIN_VALUE);
				variant = number == Integer.MIN_VALUE ? pretty(tag.getStringOr("Variant", "")) : formatVariant(id, "Variant", number);
			}
		} else if (tag.contains("RabbitType")) {
			variant = arrayValue(RABBIT_VARIANTS, tag.getIntOr("RabbitType", 0));
		} else if (tag.contains("Type") && !id.contains("mooshroom")) {
			variant = pretty(tag.getStringOr("Type", ""));
		} else if (tag.contains("type")) {
			variant = pretty(tag.getStringOr("type", ""));
		}

		if (variant != null && !variant.isEmpty()) {
			parts.add(variant);
		}

		if (tag.contains("sound_variant")) {
			parts.add("sound " + pretty(tag.getStringOr("sound_variant", "")));
		}

		return parts.isEmpty() ? "None" : String.join(", ", parts);
	}

	private static String colorValue(CompoundTag tag) {
		if (tag.contains("Color")) {
			return color(tag, "Color");
		}

		if (tag.contains("CollarColor")) {
			return color(tag, "CollarColor");
		}

		return "None";
	}

	private static String ownershipText(CompoundTag tag) {
		if (tag.contains("Owner")) {
			return "Tamed by " + ownerName(tag);
		}

		if (tag.getBooleanOr("Tame", false)) {
			return "Tamed";
		}

		if (tag.getBooleanOr("Trusting", false) || !tag.getList("Trusted").map(ListTag::isEmpty).orElse(true)) {
			return "Trusting player";
		}

		return "None";
	}

	private static String tropicalFishValue(CompoundTag tag, String field) {
		int packed = tag.getIntOr("Variant", -1);

		if (packed < 0) {
			return "None";
		}

		TropicalFish.Variant fish = new TropicalFish.Variant(packed);

		return switch (field) {
			case "pattern" -> fish.pattern().displayName().getString();
			case "base_color" -> pretty(fish.baseColor().getName());
			case "pattern_color" -> pretty(fish.patternColor().getName());
			default -> null;
		};
	}

	private static String villagerDataValue(CompoundTag tag, String field) {
		Optional<CompoundTag> data = tag.getCompound("VillagerData");

		if (data.isEmpty()) {
			return "None";
		}

		if ("level".equals(field)) {
			return String.valueOf(data.get().getIntOr("level", 1));
		}

		return pretty(data.get().getStringOr("type", "plains"));
	}

	private static void addEquipment(List<Component> lines, String id, CompoundTag tag) {
		if (!CAN_USE_EQUIPMENT.contains(id)) {
			return;
		}

		List<String> entries = new ArrayList<>();
		CompoundTag equipment = tag.getCompoundOrEmpty("equipment");

		for (String slot : EQUIPMENT_SLOTS) {
			Tag raw = equipment.get(slot);

			if (!(raw instanceof CompoundTag item)) {
				continue;
			}

			String itemId = item.getStringOr("id", "");

			if (itemId.isEmpty()) {
				continue;
			}

			int count = item.getIntOr("count", 1);
			String name = (count > 1 ? count + "x " : "") + pretty(itemId);
			entries.add(slotName(slot) + ": " + name);
		}

		if (entries.isEmpty()) {
			addInfo(lines, label("equipment"), "None");
		} else {
			addGroup(lines, label("equipment"), entries);
		}
	}

	private static void addEffects(List<Component> lines, CompoundTag tag) {
		Optional<ListTag> effects = tag.getList("active_effects");

		if (effects.isEmpty() || effects.get().isEmpty()) {
			addInfo(lines, label("effects"), "None");
			return;
		}

		List<String> names = new ArrayList<>();
		ListTag list = effects.get();

		for (int i = 0; i < list.size(); i++) {
			CompoundTag effect = list.getCompoundOrEmpty(i);
			String name = pretty(effect.getStringOr("id", "unknown"));
			int amplifier = effect.getByteOr("amplifier", (byte) 0) + 1;
			int duration = effect.getIntOr("duration", 0);

			if (duration < 0) {
				names.add(name + " " + roman(amplifier) + " (infinite)");
			} else {
				names.add(name + " " + roman(amplifier) + " (" + time(duration) + ")");
			}
		}

		addInfo(lines, label("effects"), String.join(", ", names));
	}

	private static void addInventory(List<Component> lines, CompoundTag tag) {
		List<String> entries = new ArrayList<>();
		List<String> items = new ArrayList<>();

		for (String key : List.of("Items", "Inventory")) {
			Optional<ListTag> list = tag.getList(key);

			if (list.isEmpty() || list.get().isEmpty()) {
				continue;
			}

			ListTag entriesList = list.get();

			for (int i = 0; i < entriesList.size(); i++) {
				CompoundTag item = entriesList.getCompoundOrEmpty(i);
				String itemId = item.getStringOr("id", "");

				if (itemId.isEmpty()) {
					continue;
				}

				int count = item.getIntOr("count", item.getIntOr("Count", 1));
				items.add(count + "x " + pretty(itemId));
			}
		}

		if (!items.isEmpty()) {
			entries.add("Items: " + String.join(", ", items));
		}

		int trades = tradeCount(tag);

		if (trades > 0) {
			entries.add("Trades: " + trades);
		}

		if (entries.isEmpty()) {
			addInfo(lines, label("inventory"), "None");
		} else {
			addGroup(lines, label("inventory"), entries);
		}
	}

	private static int tradeCount(CompoundTag tag) {
		Tag raw = tag.get("Offers");

		if (raw instanceof ListTag list) {
			return list.size();
		}

		if (raw instanceof CompoundTag compound) {
			return compound.getList("Recipes").map(ListTag::size).orElse(0);
		}

		return 0;
	}

	private static void addExtraStatus(List<Component> lines, CompoundTag tag) {
		List<String> entries = new ArrayList<>();
		float absorption = tag.getFloatOr("AbsorptionAmount", 0.0F);

		if (absorption > 0.0F) {
			entries.add("Absorption: " + String.format(Locale.ROOT, "%.1f", absorption));
		}

		if (tag.getBooleanOr("NoAI", false)) {
			entries.add("AI: Off");
		}

		if (tag.getBooleanOr("PersistenceRequired", false)) {
			entries.add("Despawn: Never");
		}

		if (tag.getBooleanOr("Silent", false)) {
			entries.add("Silent: Yes");
		}

		if (tag.getBooleanOr("Invulnerable", false)) {
			entries.add("Invulnerable: Yes");
		}

		if (tag.getBooleanOr("Glowing", false)) {
			entries.add("Glowing: Yes");
		}

		if (tag.getBooleanOr("NoGravity", false)) {
			entries.add("Gravity: Off");
		}

		if (entries.isEmpty()) {
			addInfo(lines, label("extra_status"), "None");
		} else {
			addGroup(lines, label("extra_status"), entries);
		}
	}

	private static void addState(List<Component> lines, CompoundTag tag) {
		List<String> states = new ArrayList<>();

		if (tag.getBooleanOr("Sitting", false)) {
			states.add("Sitting");
		}

		if (tag.getBooleanOr("Sleeping", false)) {
			states.add("Sleeping");
		}

		if (tag.getBooleanOr("Crouching", false)) {
			states.add("Crouching");
		}

		if (tag.getIntOr("InLove", 0) > 0) {
			states.add("In love");
		}

		if (tag.getBooleanOr("Sheared", false) || tag.getBooleanOr("sheared", false)) {
			states.add("Sheared");
		}

		if (tag.getShortOr("Fire", (short) 0) > 0) {
			states.add("On fire");
		}

		if (tag.getIntOr("TicksFrozen", 0) > 0) {
			states.add("Frozen");
		}

		if (tag.getBooleanOr("powered", false)) {
			states.add("Charged");
		}

		if (tag.getBooleanOr("ignited", false)) {
			states.add("Ignited");
		}

		int puff = tag.getIntOr("PuffState", 0);

		if (puff > 0) {
			states.add("Puff state: " + (puff >= 2 ? "Full" : "Half"));
		}

		addInfo(lines, label("state"), states.isEmpty() ? "None" : String.join(", ", states));
	}

	private static void addMobDetails(List<Component> lines, String id, CompoundTag tag, Config config) {
		MobTooltipData.Mob mob = MobTooltipData.forEntity(id);

		if (mob == null) {
			return;
		}

		List<String> entries = new ArrayList<>();

		for (MobTooltipData.Field field : mob.fields()) {
			if (!config.mobFieldEnabled(mob.key(), field.key())) {
				continue;
			}

			String value = mobDetailValue(id, field.key(), tag);

			if (value != null && !(config.tooltip.general.hideEmpty && "None".equals(value))) {
				entries.add(field.label().getString() + ": " + value);
			}
		}

		if (!entries.isEmpty()) {
			addGroup(lines, Component.translatable("tooltip.bucketof.mob_details", mob.name()).getString(), entries);
		}
	}

	private static String mobDetailValue(String mobKey, String field, CompoundTag tag) {
		if ("love_cause".equals(field)) {
			return ownerName(tag, "LoveCause");
		}

		if ("angry_at".equals(field)) {
			return ownerName(tag, "angry_at");
		}

		if ("anger_end_time".equals(field)) {
			long end = tag.getLongOr("anger_end_time", 0L);

			if (end <= 0L) {
				return "None";
			}

			net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;

			if (level == null) {
				return String.valueOf(end);
			}

			long left = end - level.getGameTime();
			return left <= 0L ? "None" : "Ends in " + time((int) Math.min(Integer.MAX_VALUE, left));
		}

		String generic = switch (field) {
			case "variant" -> variantValue(mobKey, tag);
			case "color" -> colorValue(tag);
			case "ownership" -> ownershipText(tag);
			case "size" -> String.valueOf(tag.contains("size") ? tag.getIntOr("size", 1) : tag.getIntOr("Size", 1));
			case "main_gene" -> tag.contains("MainGene") ? gene(tag, "MainGene") : "None";
			case "hidden_gene" -> tag.contains("HiddenGene") ? gene(tag, "HiddenGene") : "None";
			case "level" -> villagerDataValue(tag, field);
			case "village_type" -> villagerDataValue(tag, field);
			case "mushroom_type" -> tag.contains("Type") ? pretty(tag.getStringOr("Type", "")) : "None";
			case "pattern", "base_color", "pattern_color" -> tropicalFishValue(tag, field);
			default -> null;
		};

		if (generic != null) {
			return generic;
		}

		return switch (mobKey) {
			case "minecraft:goat" -> switch (field) {
				case "left_horn" -> tag.getBooleanOr("HasLeftHorn", true) ? "Present" : "Missing";
				case "right_horn" -> tag.getBooleanOr("HasRightHorn", true) ? "Present" : "Missing";
				case "screaming" -> yesNo(tag.getBooleanOr("IsScreamingGoat", false));
				default -> null;
			};
			case "minecraft:bee" -> switch (field) {
				case "nectar" -> yesNo(tag.getBooleanOr("HasNectar", false));
				case "stung" -> yesNo(tag.getBooleanOr("HasStung", false));
				case "hive" -> posText(tag.get("hive_pos"));
				case "flower" -> posText(tag.get("flower_pos"));
				case "pollination" -> "Crops grown " + tag.getIntOr("CropsGrownSincePollination", 0) + ", next " + time(tag.getIntOr("TicksSincePollination", 0));
				case "hive_cooldown" -> time(Math.max(0, tag.getIntOr("CannotEnterHiveTicks", 0)));
				default -> null;
			};
			case "minecraft:chicken" -> switch (field) {
				case "egg" -> time(tag.getIntOr("EggLayTime", 0));
				case "jockey" -> yesNo(tag.getBooleanOr("IsChickenJockey", false));
				default -> null;
			};
			case "minecraft:pig", "minecraft:strider" -> "saddle".equals(field) ? yesNo(hasEquipment(tag, "saddle")) : null;
			case "minecraft:mooshroom" -> "stew".equals(field) ? effectList(tag.get("stew_effects")) : null;
			case "minecraft:rabbit" -> "carrot_ticks".equals(field) ? String.valueOf(tag.getIntOr("MoreCarrotTicks", 0)) : null;
			case "minecraft:turtle" -> switch (field) {
				case "has_egg" -> yesNo(tag.getBooleanOr("has_egg", false));
				case "home" -> posText(tag.get("home_pos"));
				default -> null;
			};
			case "minecraft:dolphin" -> switch (field) {
				case "got_fish" -> yesNo(tag.getBooleanOr("GotFish", false));
				case "moistness" -> String.valueOf(tag.getIntOr("Moistness", 0));
				default -> null;
			};
			case "minecraft:armadillo" -> switch (field) {
				case "state" -> pretty(tag.getStringOr("state", ""));
				case "scute" -> String.valueOf(tag.getIntOr("scute_time", 0));
				default -> null;
			};
			case "minecraft:camel" -> switch (field) {
				case "pose" -> String.valueOf(tag.getIntOr("LastPoseTick", 0));
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				default -> null;
			};
			case "minecraft:happy_ghast" -> "still".equals(field) ? time(Math.max(0, tag.getIntOr("still_timeout", 0))) : null;
			case "minecraft:copper_golem" -> switch (field) {
				case "weather" -> pretty(tag.getStringOr("weather_state", ""));
				case "weather_age" -> String.valueOf(tag.getLongOr("next_weather_age", 0L));
				default -> null;
			};
			case "minecraft:snow_golem" -> "pumpkin".equals(field) ? yesNo(tag.getBooleanOr("Pumpkin", false)) : null;
			case "minecraft:iron_golem" -> "player_created".equals(field) ? yesNo(tag.getBooleanOr("PlayerCreated", false)) : null;
			case "minecraft:horse" -> switch (field) {
				case "speed" -> speedText(tag);
				case "jump" -> jumpText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				default -> null;
			};
			case "minecraft:donkey", "minecraft:mule" -> switch (field) {
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				case "chest" -> yesNo(tag.getBooleanOr("ChestedHorse", false));
				default -> null;
			};
			case "minecraft:llama" -> switch (field) {
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				case "strength" -> String.valueOf(tag.getIntOr("Strength", 1));
				case "chest" -> yesNo(tag.getBooleanOr("ChestedHorse", false));
				default -> null;
			};
			case "minecraft:trader_llama" -> switch (field) {
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				case "strength" -> String.valueOf(tag.getIntOr("Strength", 1));
				case "despawn" -> String.valueOf(tag.getIntOr("DespawnDelay", 0));
				default -> null;
			};
			case "minecraft:skeleton_horse" -> switch (field) {
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				case "skeleton_trap" -> yesNo(tag.getBooleanOr("SkeletonTrap", false));
				case "trap_time" -> String.valueOf(tag.getIntOr("SkeletonTrapTime", 0));
				default -> null;
			};
			case "minecraft:villager" -> switch (field) {
				case "xp" -> String.valueOf(tag.getIntOr("Xp", 0));
				case "food" -> String.valueOf(tag.getIntOr("FoodLevel", 0));
				case "restocks" -> String.valueOf(tag.getIntOr("RestocksToday", 0));
				case "restock_timer" -> String.valueOf(tag.getLongOr("LastRestock", 0L));
				case "gossips" -> String.valueOf(listSize(tag, "Gossips"));
				case "gossip_decay" -> String.valueOf(tag.getLongOr("LastGossipDecay", 0L));
				default -> null;
			};
			case "minecraft:wandering_trader" -> switch (field) {
				case "despawn" -> String.valueOf(tag.getIntOr("DespawnDelay", 0));
				case "wander" -> posText(tag.get("wander_target"));
				default -> null;
			};
			case "minecraft:zombie_villager" -> switch (field) {
				case "conversion_time" -> conversionText(tag, "ConversionTime");
				case "conversion_player" -> tag.get("ConversionPlayer") == null ? "None" : ownerName(tag, "ConversionPlayer");
				case "xp" -> String.valueOf(tag.getIntOr("Xp", 0));
				case "gossips" -> String.valueOf(listSize(tag, "Gossips"));
				case "break_doors" -> yesNo(tag.getBooleanOr("CanBreakDoors", false));
				case "drowned_conversion" -> conversionText(tag, "DrownedConversionTime");
				case "in_water" -> time(Math.max(0, tag.getIntOr("InWaterTime", 0)));
				case "freezing_time" -> time(tag.getIntOr("FreezingTime", 0));
				case "frostbite_conversion" -> conversionText(tag, "FrostbiteConversionTime");
				default -> null;
			};
			case "minecraft:zombie" -> switch (field) {
				case "break_doors" -> yesNo(tag.getBooleanOr("CanBreakDoors", false));
				case "drowned_conversion" -> conversionText(tag, "DrownedConversionTime");
				case "in_water" -> time(Math.max(0, tag.getIntOr("InWaterTime", 0)));
				case "freezing_time" -> time(tag.getIntOr("FreezingTime", 0));
				case "frostbite_conversion" -> conversionText(tag, "FrostbiteConversionTime");
				default -> null;
			};
			case "minecraft:piglin" -> switch (field) {
				case "immune" -> yesNo(tag.getBooleanOr("IsImmuneToZombification", false));
				case "overworld" -> String.valueOf(tag.getIntOr("TimeInOverworld", 0));
				case "cannot_hunt" -> yesNo(tag.getBooleanOr("CannotHunt", false));
				default -> null;
			};
			case "minecraft:hoglin" -> switch (field) {
				case "immune" -> yesNo(tag.getBooleanOr("IsImmuneToZombification", false));
				case "overworld" -> String.valueOf(tag.getIntOr("TimeInOverworld", 0));
				case "cannot_be_hunted" -> yesNo(tag.getBooleanOr("CannotBeHunted", false));
				default -> null;
			};
			case "minecraft:creeper" -> switch (field) {
				case "explosion_radius" -> String.valueOf(tag.getByteOr("ExplosionRadius", (byte) 3));
				case "fuse" -> String.valueOf(tag.getIntOr("Fuse", 0));
				default -> null;
			};
			case "minecraft:enderman" -> "carried_block".equals(field) ? blockName(tag.get("carriedBlockState")) : null;
			case "minecraft:shulker" -> switch (field) {
				case "attach_face" -> pretty(tag.getStringOr("AttachFace", ""));
				case "peek" -> String.valueOf(tag.getByteOr("Peek", (byte) 0));
				default -> null;
			};
			case "minecraft:sulfur_cube" -> switch (field) {
				case "fuse" -> String.valueOf(tag.getIntOr("fuse", 0));
				case "pickup_timer" -> String.valueOf(tag.getIntOr("pickup_timer", 0));
				case "from_bucket" -> yesNo(tag.getBooleanOr("from_bucket", false));
				case "was_on_ground" -> yesNo(tag.getBooleanOr("wasOnGround", false));
				default -> null;
			};
			case "minecraft:slime", "minecraft:magma_cube" -> "was_on_ground".equals(field) ? yesNo(tag.getBooleanOr("wasOnGround", false)) : null;
			case "minecraft:phantom" -> switch (field) {
				case "anchor" -> posText(tag.get("anchor_pos"));
				case "size" -> String.valueOf(tag.getIntOr("size", 1));
				default -> null;
			};
			case "minecraft:warden" -> switch (field) {
				case "anger" -> shortTag(tag.get("anger"));
				case "listener" -> shortTag(tag.get("listener"));
				default -> null;
			};
			case "minecraft:pillager", "minecraft:vindicator", "minecraft:evoker", "minecraft:illusioner", "minecraft:ravager", "minecraft:witch" -> switch (field) {
				case "wave" -> String.valueOf(tag.getIntOr("Wave", 0));
				case "patrol_leader" -> yesNo(tag.getBooleanOr("PatrolLeader", false));
				case "patrolling" -> yesNo(tag.getBooleanOr("Patrolling", false));
				case "patrol_target" -> posText(tag.get("patrol_target"));
				case "can_join_raid" -> yesNo(tag.getBooleanOr("CanJoinRaid", false));
				case "raid_id" -> tag.contains("RaidId") ? String.valueOf(tag.getIntOr("RaidId", 0)) : "None";
				case "johnny" -> "minecraft:vindicator".equals(mobKey) ? yesNo(tag.getBooleanOr("Johnny", false)) : null;
				case "spell_ticks" -> "minecraft:evoker".equals(mobKey) || "minecraft:illusioner".equals(mobKey) ? String.valueOf(tag.getIntOr("SpellTicks", 0)) : null;
				case "attack_tick" -> "minecraft:ravager".equals(mobKey) ? String.valueOf(tag.getIntOr("AttackTick", 0)) : null;
				case "stun_tick" -> "minecraft:ravager".equals(mobKey) ? String.valueOf(tag.getIntOr("StunTick", 0)) : null;
				case "roar_tick" -> "minecraft:ravager".equals(mobKey) ? String.valueOf(tag.getIntOr("RoarTick", 0)) : null;
				default -> null;
			};
			case "minecraft:allay" -> switch (field) {
				case "duplication" -> String.valueOf(tag.getIntOr("DuplicationCooldown", 0));
				case "listener" -> shortTag(tag.get("listener"));
				default -> null;
			};
			case "minecraft:vex" -> switch (field) {
				case "life_ticks" -> String.valueOf(tag.getIntOr("life_ticks", 0));
				case "bound" -> posText(tag.get("bound_pos"));
				case "owner" -> ownerName(tag, "owner");
				default -> null;
			};
			case "minecraft:armor_stand" -> switch (field) {
				case "invisible" -> yesNo(tag.getBooleanOr("Invisible", false));
				case "small" -> yesNo(tag.getBooleanOr("Small", false));
				case "show_arms" -> yesNo(tag.getBooleanOr("ShowArms", false));
				case "no_base_plate" -> yesNo(tag.getBooleanOr("NoBasePlate", false));
				case "marker" -> yesNo(tag.getBooleanOr("Marker", false));
				case "disabled_slots" -> String.valueOf(tag.getIntOr("DisabledSlots", 0));
				case "pose" -> armorStandPose(tag);
				default -> null;
			};
			case "minecraft:ender_dragon" -> switch (field) {
				case "phase" -> dragonPhase(tag.getIntOr("DragonPhase", 0));
				case "death_time" -> time(tag.getIntOr("DragonDeathTime", 0));
				case "sitting_damage" -> String.valueOf(tag.getFloatOr("sitting_damage_received", 0.0F));
				default -> null;
			};
			case "minecraft:wither" -> "invulnerable_ticks".equals(field) ? time(tag.getIntOr("Invul", 0)) : null;
			case "minecraft:bat" -> "resting".equals(field) ? yesNo((tag.getByteOr("BatFlags", (byte) 0) & 1) != 0) : null;
			case "minecraft:axolotl", "minecraft:cod", "minecraft:salmon", "minecraft:tropical_fish", "minecraft:pufferfish", "minecraft:tadpole" ->
					"from_bucket".equals(field) ? yesNo(tag.getBooleanOr("FromBucket", false)) : null;
			case "minecraft:glow_squid" -> "dark_ticks".equals(field) ? time(tag.getIntOr("DarkTicksRemaining", 0)) : null;
			case "minecraft:camel_husk" -> switch (field) {
				case "pose" -> String.valueOf(tag.getIntOr("LastPoseTick", 0));
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				default -> null;
			};
			case "minecraft:zombie_horse" -> switch (field) {
				case "speed" -> speedText(tag);
				case "temper" -> String.valueOf(tag.getIntOr("Temper", 0));
				case "bred" -> yesNo(tag.getBooleanOr("Bred", false));
				case "eating_hay" -> yesNo(tag.getBooleanOr("EatingHaystack", false));
				default -> null;
			};
			case "minecraft:creaking", "minecraft:creaking_transient" -> "home".equals(field) ? posText(tag.get("home_pos")) : null;
			case "minecraft:endermite" -> "lifetime".equals(field) ? time(tag.getIntOr("Lifetime", 0)) : null;
			case "minecraft:ghast" -> "explosion_power".equals(field) ? String.valueOf(tag.getByteOr("ExplosionPower", (byte) 1)) : null;
			case "minecraft:piglin_brute" -> switch (field) {
				case "immune" -> yesNo(tag.getBooleanOr("IsImmuneToZombification", false));
				case "overworld" -> String.valueOf(tag.getIntOr("TimeInOverworld", 0));
				default -> null;
			};
			case "minecraft:skeleton" -> switch (field) {
				case "stray_conversion" -> conversionText(tag, "StrayConversionTime");
				case "freezing_time" -> time(tag.getIntOr("FreezingTime", 0));
				default -> null;
			};
			case "minecraft:drowned", "minecraft:husk", "minecraft:frostbite", "minecraft:zombified_piglin" -> switch (field) {
				case "break_doors" -> yesNo(tag.getBooleanOr("CanBreakDoors", false));
				case "drowned_conversion" -> conversionText(tag, "DrownedConversionTime");
				case "in_water" -> time(Math.max(0, tag.getIntOr("InWaterTime", 0)));
				case "freezing_time" -> time(tag.getIntOr("FreezingTime", 0));
				case "frostbite_conversion" -> conversionText(tag, "FrostbiteConversionTime");
				case "angry_at" -> "minecraft:zombified_piglin".equals(mobKey) ? ownerName(tag, "angry_at") : null;
				default -> null;
			};
			case "minecraft:polar_bear", "minecraft:wolf" -> "angry_at".equals(field) ? ownerName(tag, "angry_at") : null;
			default -> null;
		};
	}

	private static final String[] DRAGON_PHASES = {
			"Holding pattern", "Strafing player", "Landing approach", "Landing", "Takeoff",
			"Sitting flaming", "Sitting scanning", "Sitting attacking", "Charging player", "Dying"
	};

	private static int listSize(CompoundTag tag, String key) {
		Optional<ListTag> list = tag.getList(key);
		return list.map(ListTag::size).orElse(0);
	}

	private static String armorStandPose(CompoundTag tag) {
		Tag raw = tag.get("Pose");

		if (!(raw instanceof CompoundTag pose) || !tagHasNonZero(pose)) {
			return "Default";
		}

		return "Custom";
	}

	private static boolean tagHasNonZero(Tag value) {
		if (value instanceof CompoundTag compound) {
			for (Map.Entry<String, Tag> entry : compound.entrySet()) {
				if (tagHasNonZero(entry.getValue())) {
					return true;
				}
			}

			return false;
		}

		if (value instanceof ListTag list) {
			for (int i = 0; i < list.size(); i++) {
				Optional<CompoundTag> child = list.getCompound(i);

				if (child.isPresent()) {
					if (tagHasNonZero(child.get())) {
						return true;
					}
				} else if (Math.abs(list.getDoubleOr(i, 0.0)) > 0.0001) {
					return true;
				}
			}
		}

		return false;
	}

	private static String conversionText(CompoundTag tag, String key) {
		int ticks = tag.getIntOr(key, -1);
		return ticks < 0 ? "None" : time(ticks);
	}

	private static String dragonPhase(int id) {
		return id >= 0 && id < DRAGON_PHASES.length ? DRAGON_PHASES[id] : String.valueOf(id);
	}

	private static String speedText(CompoundTag tag) {
		double value = attributeValue(tag, "minecraft:movement_speed", Attributes.MOVEMENT_SPEED, 0.0);
		return String.format(Locale.ROOT, "%.1f blocks/s", value * 43.17);
	}

	private static String jumpText(CompoundTag tag) {
		double value = attributeValue(tag, "minecraft:jump_strength", Attributes.JUMP_STRENGTH, 0.0);
		double blocks = 4.53680079 * value * value + 1.61431730 * value - 0.22656224;
		return String.format(Locale.ROOT, "%.2f (%.1f blocks)", value, blocks);
	}

	@SuppressWarnings("unchecked")
	private static double attributeValue(CompoundTag tag, String attributeId, Holder<Attribute> attribute, double fallback) {
		double base = Double.NaN;
		double add = 0.0;
		double multBase = 0.0;
		double multTotal = 0.0;
		Optional<ListTag> attributes = tag.getList("attributes");

		if (attributes.isPresent()) {
			ListTag list = attributes.get();

			for (int i = 0; i < list.size(); i++) {
				CompoundTag entry = list.getCompoundOrEmpty(i);

				if (!attributeId.equals(entry.getStringOr("id", ""))) {
					continue;
				}

				base = entry.getDoubleOr("base", Double.NaN);
				Optional<ListTag> modifiers = entry.getList("modifiers");

				if (modifiers.isPresent()) {
					ListTag mods = modifiers.get();

					for (int j = 0; j < mods.size(); j++) {
						CompoundTag mod = mods.getCompoundOrEmpty(j);
						double amount = mod.getDoubleOr("amount", 0.0);

						switch (mod.getStringOr("operation", "add_value")) {
							case "add_value" -> add += amount;
							case "add_multiplied_base" -> multBase += amount;
							case "add_multiplied_total" -> multTotal += amount;
							default -> {
							}
						}
					}
				}

				break;
			}
		}

		if (Double.isNaN(base)) {
			ResourceLocation identifier = ResourceLocation.tryParse(tag.getStringOr("id", ""));

			if (identifier != null) {
				EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(identifier).orElse(null);

				if (type != null && DefaultAttributes.hasSupplier(type)) {
					AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
					base = supplier.getBaseValue(attribute);
				}
			}
		}

		if (Double.isNaN(base)) {
			base = fallback;
		}

		return (base + add) * (1.0 + multBase) * (1.0 + multTotal);
	}

	@SuppressWarnings("unchecked")
	private static String maxHealth(CompoundTag tag) {
		double base = -1.0;
		double add = 0.0;
		double multBase = 0.0;
		double multTotal = 0.0;
		Optional<ListTag> attributes = tag.getList("attributes");

		if (attributes.isPresent()) {
			ListTag list = attributes.get();

			for (int i = 0; i < list.size(); i++) {
				CompoundTag entry = list.getCompoundOrEmpty(i);

				if (!"minecraft:max_health".equals(entry.getStringOr("id", ""))) {
					continue;
				}

				base = entry.getDoubleOr("base", -1.0);
				Optional<ListTag> modifiers = entry.getList("modifiers");

				if (modifiers.isPresent()) {
					ListTag mods = modifiers.get();

					for (int j = 0; j < mods.size(); j++) {
						CompoundTag mod = mods.getCompoundOrEmpty(j);
						double amount = mod.getDoubleOr("amount", 0.0);

						switch (mod.getStringOr("operation", "add_value")) {
							case "add_value" -> add += amount;
							case "add_multiplied_base" -> multBase += amount;
							case "add_multiplied_total" -> multTotal += amount;
							default -> {
							}
						}
					}
				}

				break;
			}
		}

		if (base < 0.0) {
			ResourceLocation identifier = ResourceLocation.tryParse(tag.getStringOr("id", ""));

			if (identifier != null) {
				EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(identifier).orElse(null);

				if (type != null && DefaultAttributes.hasSupplier(type)) {
					AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
					base = supplier.getBaseValue(Attributes.MAX_HEALTH);
				}
			}
		}

		if (base < 0.0) {
			return null;
		}

		return String.format(Locale.ROOT, "%.1f", (base + add) * (1.0 + multBase) * (1.0 + multTotal));
	}

	private static String color(CompoundTag tag, String key) {
		return arrayValue(COLORS, tag.getIntOr(key, 0));
	}

	private static String gene(CompoundTag tag, String key) {
		return arrayValue(PANDA_GENES, tag.getIntOr(key, 0));
	}

	private static String formatVariant(String id, String key, int number) {
		if ("Variant".equals(key) || "variant".equals(key)) {
			if (id.contains("axolotl")) {
				return arrayValue(AXOLOTL_VARIANTS, number);
			}

			if (id.contains("llama")) {
				return arrayValue(LLAMA_VARIANTS, number);
			}

			if (id.contains("horse")) {
				return arrayValue(HORSE_VARIANTS, number);
			}

			if (id.contains("parrot")) {
				return arrayValue(PARROT_VARIANTS, number);
			}
		}

		return String.valueOf(number);
	}

	private static String arrayValue(String[] values, int index) {
		if (index >= 0 && index < values.length) {
			return values[index];
		}

		return String.valueOf(index);
	}

	private static boolean hasEquipment(CompoundTag tag, String slot) {
		Tag raw = tag.getCompoundOrEmpty("equipment").get(slot);
		return raw instanceof CompoundTag item && !item.getStringOr("id", "").isEmpty();
	}

	private static String slotName(String key) {
		return switch (key) {
			case "mainhand" -> "Main hand";
			case "offhand" -> "Off hand";
			case "feet" -> "Feet";
			case "legs" -> "Legs";
			case "chest" -> "Chest";
			case "head" -> "Head";
			case "body" -> "Body";
			case "saddle" -> "Saddle";
			default -> pretty(key);
		};
	}

	private static String roman(int value) {
		return switch (value) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> String.valueOf(value);
		};
	}

	private static String time(int ticks) {
		int seconds = Math.max(0, ticks / 20);
		return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}

	private static String yesNo(boolean value) {
		return value ? "Yes" : "No";
	}

	private static String ownerName(CompoundTag tag) {
		return ownerName(tag, "Owner");
	}

	private static String ownerName(CompoundTag tag, String key) {
		Tag value = tag.get(key);

		if (value == null) {
			return "None";
		}

		String raw = tag.getStringOr(key, "");
		UUID uuid = null;

		if (!raw.isEmpty()) {
			try {
				uuid = UUID.fromString(raw);
			} catch (IllegalArgumentException e) {
				return raw;
			}
		} else if (value instanceof IntArrayTag array) {
			int[] parts = array.getAsIntArray();

			if (parts.length == 4) {
				uuid = new UUID(((long) parts[0] << 32) | (parts[1] & 0xffffffffL),
						((long) parts[2] << 32) | (parts[3] & 0xffffffffL));
			}
		}

		if (uuid == null) {
			String text = value.toString();
			return text.isEmpty() ? "None" : text;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.level instanceof net.minecraft.client.multiplayer.ClientLevel level) {
			for (var player : level.players()) {
				if (player.getUUID().equals(uuid)) {
					return player.getName().getString();
				}
			}
		}

		return uuid.toString();
	}

	private static String posText(Tag raw) {
		if (raw == null) {
			return "None";
		}

		if (raw instanceof IntArrayTag array) {
			int[] values = array.getAsIntArray();
			return values.length >= 3 ? values[0] + ", " + values[1] + ", " + values[2] : "None";
		}

		if (raw instanceof ListTag list && list.size() >= 3) {
			List<String> parts = new ArrayList<>();

			for (int i = 0; i < 3; i++) {
				Optional<Integer> intValue = list.getInt(i);

				if (intValue.isPresent()) {
					parts.add(String.valueOf(intValue.get()));
				} else {
					parts.add(String.format(Locale.ROOT, "%.1f", list.getDoubleOr(i, 0.0)));
				}
			}

			return String.join(", ", parts);
		}

		String text = raw.toString();
		return text.isEmpty() || "{}".equals(text) ? "None" : text;
	}

	private static String blockName(Tag raw) {
		if (raw instanceof CompoundTag compound) {
			String name = compound.getStringOr("Name", "");
			return name.isEmpty() ? "None" : pretty(name);
		}

		return raw == null ? "None" : raw.toString();
	}

	private static String shortTag(Tag raw) {
		if (raw == null) {
			return "None";
		}

		String text = raw.toString();
		return text.isEmpty() || "{}".equals(text) || "[]".equals(text) ? "None" : text;
	}

	private static String effectList(Tag raw) {
		if (raw instanceof ListTag list && !list.isEmpty()) {
			List<String> names = new ArrayList<>();

			for (int i = 0; i < list.size(); i++) {
				CompoundTag entry = list.getCompoundOrEmpty(i);
				String id = entry.getStringOr("effect", entry.getStringOr("id", ""));

				if (!id.isEmpty()) {
					int duration = entry.getIntOr("duration", 0);
					names.add(pretty(id) + (duration > 0 ? " (" + time(duration) + ")" : ""));
				}
			}

			if (!names.isEmpty()) {
				return String.join(", ", names);
			}
		}

		return shortTag(raw);
	}

	private static String pretty(String id) {
		int colon = id.indexOf(':');

		if (colon >= 0) {
			id = id.substring(colon + 1);
		}

		String[] words = id.split("[_/]");
		StringBuilder builder = new StringBuilder();

		for (String word : words) {
			if (word.isEmpty()) {
				continue;
			}

			if (!builder.isEmpty()) {
				builder.append(' ');
			}

			builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}

		return builder.toString();
	}

	private static String label(String key) {
		return Component.translatable("tooltip.bucketof.label." + key).getString();
	}

	private static void addInfo(List<Component> lines, String label, String value) {
		if (Config.get().tooltip.general.hideEmpty && "None".equals(value)) {
			return;
		}

		addWrapped(lines, label + ": " + value, ChatFormatting.WHITE);
	}

	private static void addGroup(List<Component> lines, String label, List<String> entries) {
		lines.add(Component.literal(label + ":").withStyle(ChatFormatting.WHITE));

		for (String entry : entries) {
			addWrapped(lines, "  " + entry, ChatFormatting.WHITE);
		}
	}

	private static void addWrapped(List<Component> lines, String text, ChatFormatting color) {
		for (String part : wrap(text)) {
			lines.add(Component.literal(part).withStyle(color));
		}
	}

	private static List<String> wrap(String text) {
		List<String> parts = new ArrayList<>();

		if (text.length() <= MAX_LINE_LENGTH) {
			parts.add(text);
			return parts;
		}

		int start = 0;

		while (start < text.length()) {
			int end = Math.min(start + MAX_LINE_LENGTH, text.length());

			if (end < text.length()) {
				int space = text.lastIndexOf(' ', end);

				if (space > start) {
					end = space;
				}
			}

			parts.add((start == 0 ? "" : "  ") + text.substring(start, end).stripTrailing());
			start = end;

			while (start < text.length() && text.charAt(start) == ' ') {
				start++;
			}
		}

		return parts;
	}
}
