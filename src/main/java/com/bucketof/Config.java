package com.bucketof;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

/**
 * One JSON file in the config folder, read by both the client and the server.
 *
 * <p>Settings are grouped by feature and scope:
 * <ul>
 *   <li>{@code bucketing}: server gameplay, mobs that cannot go into a bucket.</li>
 *   <li>{@code dispensers} and {@code hoppers}: server gameplay, one toggle and one blacklist each.</li>
 *   <li>{@code tooltip}: client display, mode, general sections and per-mob fields.</li>
 * </ul>
 */
public final class Config {
	/** Current config layout. Version 1 had no field and used flat top-level keys. */
	public static final int CONFIG_VERSION = 2;

	private static final String FILE_NAME = "bucketof.json";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Config file version. Used to migrate older files. */
	public int version = CONFIG_VERSION;

	/** Settings for picking up and placing mobs. */
	public Bucketing bucketing = new Bucketing();

	/** Dispensers can place and pick up mobs. Default on. */
	public Feature dispensers = new Feature();

	/** Hoppers can move filled buckets. Default on. */
	public Feature hoppers = new Feature();

	/** Tooltip settings. Client-side only. */
	public TooltipSettings tooltip = new TooltipSettings();

	/** Mobs that can never go into a bucket. Entity IDs, e.g. "minecraft:wolf". */
	public static final class Bucketing {
		public List<String> blacklist = new ArrayList<>(List.of(
				"minecraft:ender_dragon",
				"minecraft:wither",
				"minecraft:warden"
		));
	}

	/** One gameplay toggle and the mob IDs it applies to. */
	public static final class Feature {
		public boolean enabled = true;

		/** Entity IDs, e.g. "minecraft:wolf". */
		public List<String> blacklist = new ArrayList<>();
	}

	/** Tooltip mode, general sections and per-mob fields. */
	public static final class TooltipSettings {
		/** "always", "hold_key" or "never". */
		public String mode = "always";

		/** General tooltip section settings. */
		public General general = new General();

		/** Per-mob tooltip fields. Keys are entity IDs, values are enabled field keys. */
		public Map<String, List<String>> perMob = new LinkedHashMap<>();
	}

	/** Settings for the general tooltip sections. */
	public static final class General {
		// Core, shown by default.
		public boolean customName = true;
		public boolean health = true;
		public boolean age = true;
		public boolean villagerProfession = true;
		public boolean equipment = true;
		public boolean effects = true;
		public boolean state = true;
		public boolean hideEmpty = false;

		// Optional general groups, off by default.
		public boolean inventory = false;
		public boolean extraStatus = false;
		public boolean rawNbt = false;

		public General copy() {
			General copy = new General();
			copy.customName = customName;
			copy.health = health;
			copy.age = age;
			copy.hideEmpty = hideEmpty;
			copy.villagerProfession = villagerProfession;
			copy.equipment = equipment;
			copy.effects = effects;
			copy.state = state;
			copy.inventory = inventory;
			copy.extraStatus = extraStatus;
			copy.rawNbt = rawNbt;
			return copy;
		}
	}

	private static volatile Config instance;

	private Config() {
	}

	public static Config get() {
		Config config = instance;

		if (config == null) {
			synchronized (Config.class) {
				config = instance;

				if (config == null) {
					config = load();
					instance = config;
				}
			}
		}

		return config;
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	private static Config load() {
		Path path = configPath();

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				JsonElement element = JsonParser.parseReader(reader);

				if (element != null && element.isJsonObject()) {
					JsonObject root = element.getAsJsonObject();
					boolean migrated = migrate(root);
					Config config = GSON.fromJson(root, Config.class);

					if (config != null) {
						config.fixNulls();

						if (migrated) {
							backup(path);
							write(path, config);
						}

						return config;
					}
				}
			} catch (Exception e) {
				System.err.println("[Bucket of] Could not read config, using defaults: " + e.getMessage());
			}

			// The file exists but cannot be used. Keep a copy before writing defaults.
			if (!backup(path)) {
				System.err.println("[Bucket of] Could not back up the config, keeping it as it is.");
				return new Config();
			}
		}

		Config config = new Config();
		write(path, config);
		return config;
	}

	/**
	 * Moves an older config layout to the current one, in place.
	 * Returns true when the object changed and the file should be rewritten.
	 */
	private static boolean migrate(JsonObject root) {
		int oldVersion = getInt(root, "version", 0);

		if (oldVersion >= CONFIG_VERSION || !hasLegacyKeys(root)) {
			return false;
		}

		// Version 1 (no version field): flat keys at the top level.
		JsonObject bucketing = new JsonObject();

		if (root.has("entityBlacklist")) {
			bucketing.add("blacklist", root.get("entityBlacklist"));
		}

		JsonObject dispensers = readFeature(root, "dispensersEnabled", "dispenserBlacklist");
		JsonObject hoppers = readFeature(root, "hoppersEnabled", "hopperBlacklist");

		JsonObject tooltip = new JsonObject();

		if (root.has("tooltipMode")) {
			tooltip.add("mode", root.get("tooltipMode"));
		}

		JsonObject oldGeneral = root.has("tooltip") && root.get("tooltip").isJsonObject()
				? root.getAsJsonObject("tooltip")
				: new JsonObject();
		JsonObject general = new JsonObject();

		for (String key : List.of("customName", "health", "age", "villagerProfession", "equipment", "effects", "state",
				"hideEmpty", "inventory", "extraStatus", "rawNbt")) {
			if (oldGeneral.has(key)) {
				general.add(key, oldGeneral.get(key));
			}
		}

		tooltip.add("general", general);

		JsonObject perMob = new JsonObject();

		if (root.has("mobTooltip") && root.get("mobTooltip").isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("mobTooltip").entrySet()) {
				String key = entry.getKey();

				// The old "raider" group key was not an entity ID.
				if ("raider".equals(key)) {
					key = "minecraft:pillager";
				}

				perMob.add(key, entry.getValue());
			}
		}

		tooltip.add("perMob", perMob);

		for (String key : new ArrayList<>(root.keySet())) {
			root.remove(key);
		}

		root.addProperty("version", CONFIG_VERSION);
		root.add("bucketing", bucketing);
		root.add("dispensers", dispensers);
		root.add("hoppers", hoppers);
		root.add("tooltip", tooltip);
		return true;
	}

	/** True when the object has any key from the old flat config layout. */
	private static boolean hasLegacyKeys(JsonObject root) {
		for (String key : List.of("entityBlacklist", "dispensersEnabled", "dispenserBlacklist",
				"hoppersEnabled", "hopperBlacklist", "tooltipMode", "mobTooltip")) {
			if (root.has(key)) {
				return true;
			}
		}

		if (root.has("tooltip") && root.get("tooltip").isJsonObject()) {
			JsonObject oldGeneral = root.getAsJsonObject("tooltip");

			for (String key : List.of("customName", "health", "age", "villagerProfession", "equipment", "effects",
					"state", "hideEmpty", "ownership", "inventory", "extraStatus", "rawNbt", "appearance",
					"appearanceVariant", "appearanceColor", "appearanceSize", "appearancePanda", "appearanceVillager",
					"appearanceMushroom", "appearanceTropicalFish")) {
				if (oldGeneral.has(key)) {
					return true;
				}
			}
		}

		return false;
	}

	private static JsonObject readFeature(JsonObject root, String enabledKey, String blacklistKey) {
		JsonObject feature = new JsonObject();

		if (root.has(enabledKey)) {
			feature.add("enabled", root.get(enabledKey));
		}

		if (root.has(blacklistKey)) {
			feature.add("blacklist", root.get(blacklistKey));
		}

		return feature;
	}

	private static int getInt(JsonObject root, String key, int fallback) {
		JsonElement element = root.get(key);

		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
			return fallback;
		}

		return element.getAsInt();
	}

	private static boolean backup(Path path) {
		try {
			Files.copy(path, path.resolveSibling(FILE_NAME + ".bak"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			return true;
		} catch (IOException e) {
			System.err.println("[Bucket of] Could not back up the old config: " + e.getMessage());
			return false;
		}
	}

	private static void write(Path path, Config config) {
		try {
			Files.createDirectories(path.getParent());

			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			System.err.println("[Bucket of] Could not write config: " + e.getMessage());
		}
	}

	/** Writes the current config to disk. */
	public static synchronized void save() {
		Config config = get();
		config.fixNulls();
		write(configPath(), config);
	}

	private void fixNulls() {
		version = CONFIG_VERSION;

		if (bucketing == null) bucketing = new Bucketing();
		if (bucketing.blacklist == null) bucketing.blacklist = new ArrayList<>();
		if (dispensers == null) dispensers = new Feature();
		if (dispensers.blacklist == null) dispensers.blacklist = new ArrayList<>();
		if (hoppers == null) hoppers = new Feature();
		if (hoppers.blacklist == null) hoppers.blacklist = new ArrayList<>();
		if (tooltip == null) tooltip = new TooltipSettings();
		if (tooltip.mode == null) tooltip.mode = "always";
		if (tooltip.general == null) tooltip.general = new General();
		if (tooltip.perMob == null) tooltip.perMob = new LinkedHashMap<>();
	}

	public boolean mobFieldEnabled(String entityId, String fieldKey) {
		if (tooltip == null || tooltip.perMob == null) {
			return false;
		}

		List<String> fields = tooltip.perMob.get(entityId);
		return fields != null && fields.contains(fieldKey);
	}

	public boolean tooltipVisible(boolean keyDown) {
		String mode = tooltip == null || tooltip.mode == null
				? "always"
				: tooltip.mode.toLowerCase(Locale.ROOT).trim();

		return switch (mode) {
			case "never" -> false;
			case "hold_key" -> keyDown;
			default -> true;
		};
	}

	public boolean isIdInList(List<String> list, String id) {
		if (list == null || id == null || id.isEmpty()) {
			return false;
		}

		for (String entry : list) {
			if (entry != null && entry.trim().equalsIgnoreCase(id)) {
				return true;
			}
		}

		return false;
	}
}
