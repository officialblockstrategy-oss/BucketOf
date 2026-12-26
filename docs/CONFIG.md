# Bucket of config reference

This file explains every setting in `config/bucketof.json` and how the mod works. For the main guide, see [README.md](../README.md).

Some settings are server rules: `bucketing`, `dispensers` and `hoppers`. One group is for display: `tooltip`. The client and the server both read this file. Restart the game after you edit it by hand. The in-game screens save changes for you.

## How to use

- Pick up a mob: hold Shift and click a mob with an empty bucket.
- Put a mob down: hold Shift and click the ground with a filled bucket.
- A filled bucket is one mob. It has the name `Bucket of <mob>`, a glint, and a stack size of one. It cannot scoop water, lava or powder snow.
- A mob in a bucket keeps its saved data, such as health, name, equipment, age and effects.
- A rider stack, such as a chicken jockey, is caught and placed as one group.
- A mob on a lead drops the lead when caught.
- Only living mobs can go into a bucket. Players cannot.

## Full example

```json
{
  "version": 2,
  "bucketing": {
    "blacklist": [
      "minecraft:ender_dragon",
      "minecraft:wither",
      "minecraft:warden"
    ]
  },
  "dispensers": {
    "enabled": true,
    "blacklist": []
  },
  "hoppers": {
    "enabled": true,
    "blacklist": []
  },
  "tooltip": {
    "mode": "always",
    "general": {
      "customName": true,
      "health": true,
      "age": true,
      "villagerProfession": true,
      "equipment": true,
      "effects": true,
      "state": true,
      "hideEmpty": false,
      "inventory": false,
      "extraStatus": false,
      "rawNbt": false
    },
    "perMob": {}
  }
}
```

## Top-level keys

- `version`: config layout version. Older files are moved to the new layout on load. The old file is kept as `bucketof.json.bak`.
- `bucketing.blacklist`: mobs that cannot go into a bucket. Use entity IDs like `minecraft:wolf`. The default list is the Ender Dragon, the Wither and the Warden.
- `dispensers.enabled`: `false` stops dispensers from placing and picking up mobs. Default `true`.
- `dispensers.blacklist`: mobs that dispensers cannot place or pick up.
- `hoppers.enabled`: `false` stops hoppers from moving filled buckets. Default `true`.
- `hoppers.blacklist`: mobs that hoppers cannot move in a filled bucket.

## Mob blacklist

By default, you cannot bucket the Ender Dragon, the Wither or the Warden. Add or remove mobs in the settings or in `bucketing.blacklist`. This list stops players and dispensers from catching or placing those mobs. Hoppers use their own list, `hoppers.blacklist`.

## Redstone

Dispensers and hoppers can move mobs in buckets. Both are on by default and can be turned off in the settings.

- Dispenser with an empty bucket: pick up a living mob in the block in front. If no mob can be picked up, nothing happens.
- Dispenser with a filled bucket: place the mob in the block in front when there is free space. If the mob is blocked or there is no space, the filled bucket stays in the dispenser.
- Dispenser blacklist: the mobs that a dispenser cannot place or pick up. The main blacklist also applies.
- Hopper: moves filled buckets like normal items. If `hoppers.enabled` is `false`, or the mob is on `hoppers.blacklist`, the hopper does not move that filled bucket. Empty buckets move as usual.
- Dispensers do not give the secret advancements. Only a player who catches a mob by hand gets them.

### Blacklist example

This lets you bucket the Warden, but still blocks the Ender Dragon and the Wither:

```json
"bucketing": {
  "blacklist": [
    "minecraft:ender_dragon",
    "minecraft:wither"
  ]
}
```

## Tooltip

### Mode

`tooltip.mode` can be:
- `always`: the tooltip shows all the time. Default.
- `hold_key`: the tooltip shows only while you hold the key.
- `never`: the tooltip never shows.

You can set the key in Options, Controls, Miscellaneous. It is unbound by default.

Hover over a filled bucket to see a summary of the bucketed mob. By default it shows the custom name, health and max health, age, villager profession, equipment, effects and state. You can turn on more in the config: inventory and trades, extra status and raw NBT, plus appearance and ownership details and other details for single mob types. The in-game tooltip screen has a General page and a Per-mob page.

### General sections

Each key in `tooltip.general` turns one line or group on or off.

On by default:
- `customName`: show `Name: ...` for a renamed mob. Default `true`.
- `health`: show health and max health. Default `true`.
- `age`: show Adult or Baby. Default `true`.
- `villagerProfession`: show the profession for villagers. Default `true`.
- `equipment`: show worn and held items. Default `true`.
- `effects`: show active effects and timers. Default `true`.
- `state`: show sitting, sheared, on fire and so on. Default `true`.

Off by default:
- `hideEmpty`: hide lines that would say `None`. It hides them in general lines and per-mob lines. Default `false`.
- `inventory`: items and trade count. Default `false`.
- `extraStatus`: absorption, AI off, despawn rule, silent, invulnerable, glowing, gravity. Default `false`.
- `rawNbt`: full saved NBT, shown last. Default `false`.

Appearance and ownership details are not in the general section. They are per-mob fields: `variant`, `color`, `size`, `main_gene`, `hidden_gene`, `level`, `village_type`, `mushroom_type`, `pattern`, `base_color`, `pattern_color` and `ownership`. Turn them on for the mobs you want.

Example: hide empty lines:

```json
"general": {
  "hideEmpty": true
}
```

Keep the keys you do not change. The game fills missing keys with defaults.

### Per-mob fields

`tooltip.perMob` maps an entity ID to a list of field keys. It is empty by default, so all per-mob details are off.

Example: show a goat's horns and a horse's speed:

```json
"perMob": {
  "minecraft:goat": ["left_horn", "right_horn"],
  "minecraft:horse": ["speed"]
}
```

Raider types share the key `minecraft:pillager`. Creaking and its transient form share `minecraft:creaking`. Armor Stand has fields, but its mob checkbox turns on no fields. Pick them by hand:

```json
"perMob": {
  "minecraft:armor_stand": ["invisible", "show_arms"]
}
```

The per-mob screen groups mobs as Animals, Monsters, Bosses and Other. Use the search box to find a mob by name, entity ID or field name. `Enabled only` hides mobs with no fields on. `Turn all on` and `Turn all off` apply to the mobs shown in the current search. Hover over a checkbox to see a short tip.

#### Field groups

Animals and pets:
- Goat: `left_horn`, `right_horn`, `screaming`, `love_cause`
- Bee: `nectar`, `stung`, `hive`, `flower`, `pollination`, `hive_cooldown`, `angry_at`, `anger_end_time`, `love_cause`
- Chicken: `variant`, `egg`, `jockey`, `love_cause`
- Pig: `variant`, `saddle`, `love_cause`
- Strider: `saddle`, `love_cause`
- Mooshroom: `mushroom_type`, `stew`, `love_cause`
- Rabbit: `variant`, `carrot_ticks`, `love_cause`
- Turtle: `has_egg`, `home`, `love_cause`
- Dolphin: `got_fish`, `moistness`
- Armadillo: `state`, `scute`, `love_cause`
- Camel, Camel Husk: `pose`, `speed`, `temper`, `bred`, `eating_hay`, `ownership`, `love_cause`
- Happy Ghast: `still`, `love_cause`
- Copper Golem: `weather`, `weather_age`
- Snow Golem: `pumpkin`
- Iron Golem: `player_created`, `angry_at`, `anger_end_time`
- Horse: `variant`, `speed`, `jump`, `temper`, `bred`, `eating_hay`, `ownership`, `love_cause`
- Donkey, Mule: `speed`, `temper`, `bred`, `eating_hay`, `chest`, `ownership`, `love_cause`
- Llama: `variant`, `speed`, `temper`, `bred`, `eating_hay`, `strength`, `chest`, `ownership`, `love_cause`
- Trader Llama: `variant`, `speed`, `temper`, `bred`, `eating_hay`, `strength`, `despawn`, `ownership`, `love_cause`
- Skeleton Horse: `speed`, `temper`, `bred`, `eating_hay`, `skeleton_trap`, `trap_time`, `ownership`, `love_cause`
- Zombie Horse: `speed`, `temper`, `bred`, `eating_hay`, `ownership`, `love_cause`
- Bat: `resting`
- Axolotl: `variant`, `from_bucket`, `love_cause`
- Cod: `from_bucket`
- Salmon: `variant`, `from_bucket`
- Tropical Fish: `pattern`, `base_color`, `pattern_color`, `from_bucket`. It shows the saved fish data as words, not a number.
- Pufferfish: `from_bucket`
- Tadpole: `from_bucket`
- Glow Squid: `dark_ticks`
- Polar Bear: `angry_at`, `anger_end_time`, `love_cause`
- Wolf: `variant`, `color`, `ownership`, `angry_at`, `anger_end_time`, `love_cause`
- Nautilus, Zombie Nautilus: `ownership`, `love_cause`
- Cow: `variant`, `love_cause`
- Cat: `variant`, `color`, `ownership`, `love_cause`
- Ocelot: `ownership`, `love_cause`
- Panda: `main_gene`, `hidden_gene`, `love_cause`
- Parrot: `variant`, `ownership`, `love_cause`
- Sheep: `color`, `love_cause`
- Fox: `variant`, `ownership`, `love_cause`
- Frog, Sniffer: `love_cause`
- Squid: no per-mob fields. Its data is in the general sections.

Villagers and traders:
- Villager: `level`, `village_type`, `xp`, `food`, `restocks`, `restock_timer`, `gossips`, `gossip_decay`
- Wandering Trader: `despawn`, `wander`
- Zombie Villager: `level`, `village_type`, `conversion_time`, `conversion_player`, `xp`, `gossips`, `break_doors`, `drowned_conversion`, `in_water`, `freezing_time`, `frostbite_conversion`

Monsters:
- Zombie: `break_doors`, `drowned_conversion`, `in_water`, `freezing_time`, `frostbite_conversion`
- Drowned, Husk, Frostbite: `break_doors`, `drowned_conversion`, `in_water`, `freezing_time`, `frostbite_conversion`
- Zombified Piglin: `break_doors`, `drowned_conversion`, `in_water`, `freezing_time`, `frostbite_conversion`, `angry_at`, `anger_end_time`
- Skeleton: `stray_conversion`, `freezing_time`
- Piglin: `immune`, `overworld`, `cannot_hunt`
- Piglin Brute: `immune`, `overworld`
- Hoglin: `immune`, `overworld`, `cannot_be_hunted`, `love_cause`
- Creeper: `explosion_radius`, `fuse`
- Enderman: `carried_block`, `angry_at`, `anger_end_time`
- Shulker: `color`, `attach_face`, `peek`
- Sulfur Cube: `size`, `fuse`, `pickup_timer`, `from_bucket`, `was_on_ground`
- Slime, Magma Cube: `size`, `was_on_ground`
- Phantom: `anchor`, `size`
- Warden: `anger`, `listener`
- Raider (Pillager, Vindicator, Evoker, Illusioner, Ravager, Witch): `wave`, `patrol_leader`, `patrolling`, `patrol_target`, `can_join_raid`, `raid_id`, `johnny`, `spell_ticks`, `attack_tick`, `stun_tick`, `roar_tick`. `johnny` shows only for a Vindicator. `spell_ticks` shows only for an Evoker or Illusioner. Attack, stun and roar timers show only for a Ravager.
- Allay: `duplication`, `listener`
- Vex: `life_ticks`, `bound`, `owner`
- Creaking: `home`
- Endermite: `lifetime`
- Ghast: `explosion_power`
- Ender Dragon: `phase`, `death_time`, `sitting_damage`
- Wither: `invulnerable_ticks`
- Blaze, Breeze, Cave Spider, Guardian, Elder Guardian, Giant, Silverfish, Spider, Stray, Parched, Wither Skeleton, Bogged: no per-mob fields. Their data is in the general lines.

Armor Stand: `invisible`, `small`, `show_arms`, `no_base_plate`, `marker`, `disabled_slots`, `pose`. All off by default. Its mob checkbox turns on no fields, because it has no default fields. Turn on the fields you want one by one.

### Secret advancements

Picking up a boss mob with a bucket in your hand gives a hidden advancement. Each is a challenge with an enchanted bucket icon and is hidden until earned.

- Ender Dragon: `bucketof:capturing_the_end`, `...Capture? The End?`. Description: `Catch the Ender Dragon in a bucket.` It is a child of `minecraft:end/root` in `data/bucketof/advancement/capturing_the_end.json`.
- Wither: `bucketof:capturing_the_wither`, `Huh... Was That Supposed to Happen?`. Description: `Catch the Wither in a bucket. Remove minecraft:wither from the blacklist first.` It is a child of `minecraft:adventure/root` in `data/bucketof/advancement/capturing_the_wither.json`.
- Warden: `bucketof:capturing_the_warden`, `Now THAT'S a Legendary Pokemon`. Description: `Catch the Warden in a bucket. Remove minecraft:warden from the blacklist first.` It is a child of `minecraft:adventure/root` in `data/bucketof/advancement/capturing_the_warden.json`.
- Every mob: `bucketof:capturing_all_mobs`, `Have You Tried Cobblemon?`. Description: `Catch one of every mob type in a bucket. Variants do not count.` It is a child of `minecraft:adventure/root` in `data/bucketof/advancement/capturing_all_mobs.json`.

The Wither and the Warden are on the default blacklist, so they can only be caught after you remove them from it. The every-mob advancement needs those three too, so it also needs the Ender Dragon, Wither and Warden off the blacklist. The every-mob list is built from all living entity types in the game registry. If you install a mod that adds living mobs, those mobs also count toward the advancement.

A dispenser does not give these advancements. Only a player who catches the mob by hand gets it. A mob counts as caught by its entity ID, so variants such as a sheep's wool color or a villager's job count as one mob. The set of caught mobs is saved on the player, keeps after death, and counts each mob ID only once. The Player, Giant, Illusioner and Mannequin are not required, because they cannot be caught in normal survival play.

#### Ender Dragon fight

When the dragon is not on the blacklist, you can bucket the End fight dragon. Catching it ends the fight the same way a kill does: the boss bar goes away, the exit portal opens, and the dragon egg and gateways appear once. A dragon that is dying cannot be bucketed. The dragon gives no XP when caught. A dragon placed from a bucket has a new identity, so it never joins a fight and cannot open another portal or spawn another egg. A placed dragon also gives no XP when killed. Kill it to get the Free the End advancement. On a server, catching the fight dragon ends the fight for all players. To block the End fight dragon, put `minecraft:ender_dragon` on `bucketing.blacklist`.

## Modded mobs

In theory, the mod works with most modded entities. Any living mob from another mod can be caught and placed if it saves and loads its data with normal entity NBT. Players and entities that do not save to NBT cannot be caught or come back empty.

- General tooltip lines read common NBT keys such as `CustomName`, `Health`, `Age` and `IsBaby`. If a modded mob uses different keys, turn on `rawNbt` to see its saved data.
- Per-mob fields exist only for the built-in mob list in `MobTooltipData`. The tooltip screen ignores entries for entity IDs or field keys that are not in that list. Hand edits to `tooltip.perMob` for an unknown mob do nothing, and the tooltip screen drops them when it saves.
- The every-mob advancement counts all registered living mob types, so modded living mobs also count when their mod is installed.

To add per-mob tooltip support for a modded mob, change the source code:

1. Add a `mob(...)` entry to `MOBS` in `src/main/java/com/bucketof/MobTooltipData.java`. Give the entity ID, a name key such as `bucketof.mob.mymob`, and the field list, for example `f("my_field")`. Add more entity IDs at the end if several mobs share the same fields.
2. Add the value code for those fields in `mobDetailValue` in `src/main/java/com/bucketof/BucketOfClient.java`. Read the saved NBT by its key. Return `"None"` when the data is missing so `hideEmpty` can hide the line.
3. Add language keys to `src/main/resources/assets/bucketof/lang/en_us.json`: `bucketof.mob.<name>` for the mob name, `bucketof.mob.field.<field>` for the field label, and `bucketof.tooltip.mob_field.<field>` for the hover tip.
4. If the mob keeps links to the old world, add cleanup in `BucketMob.sanitizeForPlacement`, next to the bee, turtle and phantom cases.
5. Build the mod again. Then turn on the new fields on the Per-mob page.

## Saved states that change on placement

- A leashed mob drops its lead when bucketed.
- On placement, the mod clears old world links: leash data, bee hive and flower positions, Turtle home, Creaking home, Phantom anchor, Wandering Trader wander target, raider patrol target and raid ID, Allay and Warden listeners, and Vex bound position and owner.
- The Enderman carried block stays.
- Rider stacks stay together.
- Each mob in the stack gets a new UUID when placed.

## In-game screens

The config screens are the easiest way to change settings.

- Main screen: mob blacklist, dispenser and hopper options, tooltip settings. A Mob ID box turns red when the ID is unknown. A red line under the box names the bad ID and suggests the closest real ID when there is one. The hover tip also names the bad ID. A bad ID is only a warning. `Done` still saves it, and the ID then matches no mob. The default blocked mobs are listed under the blacklist.
- Tooltip screen: General page and Per-mob page. Hover over checkboxes for short tips.
- Done saves. Cancel closes without saving. Reset defaults asks you to confirm first, then restores the starting values.
