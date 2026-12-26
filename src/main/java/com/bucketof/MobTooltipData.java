package com.bucketof;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.network.chat.Component;

/**
 * The per-mob tooltip fields that a player can turn on.
 * Mob keys are entity IDs and per-mob settings use these keys.
 * Labels are translation keys.
 */
public final class MobTooltipData {
	public record Field(String key, String labelKey, boolean defaultOn) {
		public Component label() {
			return Component.translatable(labelKey);
		}
	}

	public record Mob(String key, String nameKey, List<String> ids, List<Field> fields) {
		public Component name() {
			return Component.translatable(nameKey);
		}
	}

	private static final Set<String> BOSSES = Set.of(
			"minecraft:ender_dragon", "minecraft:wither", "minecraft:warden"
	);

	private static final Set<String> ANIMALS = Set.of(
			"minecraft:goat", "minecraft:bee", "minecraft:chicken", "minecraft:pig", "minecraft:strider",
			"minecraft:mooshroom", "minecraft:rabbit", "minecraft:turtle", "minecraft:dolphin",
			"minecraft:armadillo", "minecraft:camel", "minecraft:camel_husk", "minecraft:happy_ghast",
			"minecraft:copper_golem", "minecraft:snow_golem", "minecraft:iron_golem", "minecraft:horse",
			"minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama",
			"minecraft:skeleton_horse", "minecraft:zombie_horse", "minecraft:villager",
			"minecraft:wandering_trader", "minecraft:allay", "minecraft:axolotl", "minecraft:cod",
			"minecraft:salmon", "minecraft:tropical_fish", "minecraft:pufferfish", "minecraft:glow_squid",
			"minecraft:bat", "minecraft:polar_bear", "minecraft:wolf", "minecraft:cow", "minecraft:cat",
			"minecraft:ocelot", "minecraft:panda", "minecraft:parrot", "minecraft:sheep", "minecraft:frog",
			"minecraft:tadpole", "minecraft:sniffer", "minecraft:fox", "minecraft:nautilus",
			"minecraft:zombie_nautilus"
	);

	/** Returns the settings group for a mob: animals, monsters, bosses or other. */
	public static String groupKey(String mobKey) {
		if (BOSSES.contains(mobKey)) {
			return "bosses";
		}

		if (ANIMALS.contains(mobKey)) {
			return "animals";
		}

		if ("minecraft:armor_stand".equals(mobKey)) {
			return "other";
		}

		return "monsters";
	}

	private MobTooltipData() {
	}

	private static Field f(String key) {
		return f(key, true);
	}

	private static Field f(String key, boolean defaultOn) {
		return new Field(key, "bucketof.mob.field." + key, defaultOn);
	}

	private static Mob mob(String key, String nameKey, List<Field> fields, String... extraIds) {
		List<String> ids = new ArrayList<>();
		ids.add(key);

		for (String id : extraIds) {
			ids.add(id);
		}

		return new Mob(key, nameKey, List.copyOf(ids), fields);
	}

	public static final List<Mob> MOBS = List.of(
			mob("minecraft:goat", "bucketof.mob.goat", List.of(
					f("left_horn"),
					f("right_horn"),
					f("screaming"),
					f("love_cause")
			)),
			mob("minecraft:bee", "bucketof.mob.bee", List.of(
					f("nectar"),
					f("stung"),
					f("hive"),
					f("flower"),
					f("pollination"),
					f("hive_cooldown"),
					f("angry_at"),
					f("anger_end_time"),
					f("love_cause")
			)),
			mob("minecraft:chicken", "bucketof.mob.chicken", List.of(
					f("variant"),
					f("egg"),
					f("jockey"),
					f("love_cause")
			)),
			mob("minecraft:pig", "bucketof.mob.pig", List.of(
					f("variant"),
					f("saddle"),
					f("love_cause")
			)),
			mob("minecraft:strider", "bucketof.mob.strider", List.of(
					f("saddle"),
					f("love_cause")
			)),
			mob("minecraft:mooshroom", "bucketof.mob.mooshroom", List.of(
					f("mushroom_type"),
					f("stew"),
					f("love_cause")
			)),
			mob("minecraft:rabbit", "bucketof.mob.rabbit", List.of(
					f("variant"),
					f("carrot_ticks"),
					f("love_cause")
			)),
			mob("minecraft:turtle", "bucketof.mob.turtle", List.of(
					f("has_egg"),
					f("home"),
					f("love_cause")
			)),
			mob("minecraft:dolphin", "bucketof.mob.dolphin", List.of(
					f("got_fish"),
					f("moistness")
			)),
			mob("minecraft:armadillo", "bucketof.mob.armadillo", List.of(
					f("state"),
					f("scute"),
					f("love_cause")
			)),
			mob("minecraft:camel", "bucketof.mob.camel", List.of(
					f("pose"),
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:happy_ghast", "bucketof.mob.happy_ghast", List.of(
					f("still"),
					f("love_cause")
			)),
			mob("minecraft:copper_golem", "bucketof.mob.copper_golem", List.of(
					f("weather"),
					f("weather_age")
			)),
			mob("minecraft:snow_golem", "bucketof.mob.snow_golem", List.of(
					f("pumpkin")
			)),
			mob("minecraft:iron_golem", "bucketof.mob.iron_golem", List.of(
					f("player_created"),
					f("angry_at"),
					f("anger_end_time")
			)),
			mob("minecraft:horse", "bucketof.mob.horse", List.of(
					f("variant"),
					f("speed"),
					f("jump"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:donkey", "bucketof.mob.donkey", List.of(
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("chest"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:mule", "bucketof.mob.mule", List.of(
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("chest"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:llama", "bucketof.mob.llama", List.of(
					f("variant"),
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("strength"),
					f("chest"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:trader_llama", "bucketof.mob.trader_llama", List.of(
					f("variant"),
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("strength"),
					f("despawn"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:skeleton_horse", "bucketof.mob.skeleton_horse", List.of(
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("skeleton_trap"),
					f("trap_time"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:villager", "bucketof.mob.villager", List.of(
					f("level"),
					f("village_type"),
					f("xp"),
					f("food"),
					f("restocks"),
					f("restock_timer"),
					f("gossips"),
					f("gossip_decay")
			)),
			mob("minecraft:wandering_trader", "bucketof.mob.wandering_trader", List.of(
					f("despawn"),
					f("wander")
			)),
			mob("minecraft:zombie_villager", "bucketof.mob.zombie_villager", List.of(
					f("level"),
					f("village_type"),
					f("conversion_time"),
					f("conversion_player"),
					f("xp"),
					f("gossips"),
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion")
			)),
			mob("minecraft:zombie", "bucketof.mob.zombie", List.of(
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion")
			)),
			mob("minecraft:piglin", "bucketof.mob.piglin", List.of(
					f("immune"),
					f("overworld"),
					f("cannot_hunt")
			)),
			mob("minecraft:hoglin", "bucketof.mob.hoglin", List.of(
					f("immune"),
					f("overworld"),
					f("cannot_be_hunted"),
					f("love_cause")
			)),
			mob("minecraft:creeper", "bucketof.mob.creeper", List.of(
					f("explosion_radius"),
					f("fuse")
			)),
			mob("minecraft:enderman", "bucketof.mob.enderman", List.of(
					f("carried_block"),
					f("angry_at"),
					f("anger_end_time")
			)),
			mob("minecraft:shulker", "bucketof.mob.shulker", List.of(
					f("color"),
					f("attach_face"),
					f("peek")
			)),
			mob("minecraft:sulfur_cube", "bucketof.mob.sulfur_cube", List.of(
					f("size"),
					f("fuse"),
					f("pickup_timer"),
					f("from_bucket"),
					f("was_on_ground")
			)),
			mob("minecraft:phantom", "bucketof.mob.phantom", List.of(
					f("anchor"),
					f("size")
			)),
			mob("minecraft:warden", "bucketof.mob.warden", List.of(
					f("anger"),
					f("listener")
			)),
			mob("minecraft:pillager", "bucketof.mob.raider", List.of(
					f("wave"),
					f("patrol_leader"),
					f("patrolling"),
					f("patrol_target"),
					f("can_join_raid"),
					f("raid_id"),
					f("johnny"),
					f("spell_ticks"),
					f("attack_tick"),
					f("stun_tick"),
					f("roar_tick")
			), "minecraft:vindicator", "minecraft:evoker", "minecraft:illusioner", "minecraft:ravager", "minecraft:witch"),
			mob("minecraft:allay", "bucketof.mob.allay", List.of(
					f("duplication"),
					f("listener")
			)),
			mob("minecraft:vex", "bucketof.mob.vex", List.of(
					f("life_ticks"),
					f("bound"),
					f("owner")
			)),
			mob("minecraft:armor_stand", "bucketof.mob.armor_stand", List.of(
					f("invisible", false),
					f("small", false),
					f("show_arms", false),
					f("no_base_plate", false),
					f("marker", false),
					f("disabled_slots", false),
					f("pose", false)
			)),
			mob("minecraft:ender_dragon", "bucketof.mob.ender_dragon", List.of(
					f("phase"),
					f("death_time"),
					f("sitting_damage")
			)),
			mob("minecraft:wither", "bucketof.mob.wither", List.of(
					f("invulnerable_ticks")
			)),
			mob("minecraft:bat", "bucketof.mob.bat", List.of(
					f("resting")
			)),
			mob("minecraft:axolotl", "bucketof.mob.axolotl", List.of(
					f("variant"),
					f("from_bucket"),
					f("love_cause")
			)),
			mob("minecraft:cod", "bucketof.mob.cod", List.of(
					f("from_bucket")
			)),
			mob("minecraft:salmon", "bucketof.mob.salmon", List.of(
					f("variant"),
					f("from_bucket")
			)),
			mob("minecraft:tropical_fish", "bucketof.mob.tropical_fish", List.of(
					f("pattern"),
					f("base_color"),
					f("pattern_color"),
					f("from_bucket")
			)),
			mob("minecraft:pufferfish", "bucketof.mob.pufferfish", List.of(
					f("from_bucket")
			)),
			mob("minecraft:glow_squid", "bucketof.mob.glow_squid", List.of(
					f("dark_ticks")
			)),
			mob("minecraft:camel_husk", "bucketof.mob.camel_husk", List.of(
					f("pose"),
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:zombie_horse", "bucketof.mob.zombie_horse", List.of(
					f("speed"),
					f("temper"),
					f("bred"),
					f("eating_hay"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:creaking", "bucketof.mob.creaking", List.of(
					f("home")
			), "minecraft:creaking_transient"),
			mob("minecraft:endermite", "bucketof.mob.endermite", List.of(
					f("lifetime")
			)),
			mob("minecraft:ghast", "bucketof.mob.ghast", List.of(
					f("explosion_power")
			)),
			mob("minecraft:piglin_brute", "bucketof.mob.piglin_brute", List.of(
					f("immune"),
					f("overworld")
			)),
			mob("minecraft:skeleton", "bucketof.mob.skeleton", List.of(
					f("stray_conversion"),
					f("freezing_time")
			)),
			mob("minecraft:drowned", "bucketof.mob.drowned", List.of(
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion")
			)),
			mob("minecraft:husk", "bucketof.mob.husk", List.of(
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion")
			)),
			mob("minecraft:frostbite", "bucketof.mob.frostbite", List.of(
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion")
			)),
			mob("minecraft:zombified_piglin", "bucketof.mob.zombified_piglin", List.of(
					f("break_doors"),
					f("drowned_conversion"),
					f("in_water"),
					f("freezing_time"),
					f("frostbite_conversion"),
					f("angry_at"),
					f("anger_end_time")
			)),
			mob("minecraft:polar_bear", "bucketof.mob.polar_bear", List.of(
					f("angry_at"),
					f("anger_end_time"),
					f("love_cause")
			)),
			mob("minecraft:wolf", "bucketof.mob.wolf", List.of(
					f("variant"),
					f("color"),
					f("ownership"),
					f("angry_at"),
					f("anger_end_time"),
					f("love_cause")
			)),
			mob("minecraft:cow", "bucketof.mob.cow", List.of(
					f("variant"),
					f("love_cause")
			)),
			mob("minecraft:cat", "bucketof.mob.cat", List.of(
					f("variant"),
					f("color"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:ocelot", "bucketof.mob.ocelot", List.of(
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:panda", "bucketof.mob.panda", List.of(
					f("main_gene"),
					f("hidden_gene"),
					f("love_cause")
			)),
			mob("minecraft:parrot", "bucketof.mob.parrot", List.of(
					f("variant"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:sheep", "bucketof.mob.sheep", List.of(
					f("color"),
					f("love_cause")
			)),
			mob("minecraft:frog", "bucketof.mob.frog", List.of(
					f("love_cause")
			)),
			mob("minecraft:sniffer", "bucketof.mob.sniffer", List.of(
					f("love_cause")
			)),
			mob("minecraft:fox", "bucketof.mob.fox", List.of(
					f("variant"),
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:nautilus", "bucketof.mob.nautilus", List.of(
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:zombie_nautilus", "bucketof.mob.zombie_nautilus", List.of(
					f("ownership"),
					f("love_cause")
			)),
			mob("minecraft:tadpole", "bucketof.mob.tadpole", List.of(
					f("from_bucket")
			)),
			mob("minecraft:slime", "bucketof.mob.slime", List.of(
					f("size"),
					f("was_on_ground")
			)),
			mob("minecraft:magma_cube", "bucketof.mob.magma_cube", List.of(
					f("size"),
					f("was_on_ground")
			))
	);

	private static final Map<String, Mob> BY_ID = buildIndex();

	private static Map<String, Mob> buildIndex() {
		Map<String, Mob> index = new HashMap<>();

		for (Mob mob : MOBS) {
			for (String id : mob.ids()) {
				index.put(id, mob);
			}
		}

		return Map.copyOf(index);
	}

	public static Mob forEntity(String entityId) {
		return BY_ID.get(entityId);
	}
}
