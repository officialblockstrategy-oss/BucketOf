package com.bucketof;

import java.util.AbstractMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Small NBT helpers that give the older 1.21.1 NBT API the newer lookup style. */
final class NbtCompat {
	private NbtCompat() {
	}

	static String str(CompoundTag tag, String key, String fallback) {
		return tag.contains(key) ? tag.getString(key) : fallback;
	}

	static int num(CompoundTag tag, String key, int fallback) {
		return tag.contains(key) ? tag.getInt(key) : fallback;
	}

	static long lng(CompoundTag tag, String key, long fallback) {
		return tag.contains(key) ? tag.getLong(key) : fallback;
	}

	static float flt(CompoundTag tag, String key, float fallback) {
		return tag.contains(key) ? tag.getFloat(key) : fallback;
	}

	static double dbl(CompoundTag tag, String key, double fallback) {
		return tag.contains(key) ? tag.getDouble(key) : fallback;
	}

	static boolean bool(CompoundTag tag, String key, boolean fallback) {
		return tag.contains(key) ? tag.getBoolean(key) : fallback;
	}

	static byte byteVal(CompoundTag tag, String key, byte fallback) {
		return tag.contains(key) ? tag.getByte(key) : fallback;
	}

	static short shortVal(CompoundTag tag, String key, short fallback) {
		return tag.contains(key) ? tag.getShort(key) : fallback;
	}

	static Optional<CompoundTag> compound(CompoundTag tag, String key) {
		Tag value = tag.get(key);
		return value instanceof CompoundTag compound ? Optional.of(compound) : Optional.empty();
	}

	static CompoundTag compoundOrEmpty(CompoundTag tag, String key) {
		Tag value = tag.get(key);
		return value instanceof CompoundTag compound ? compound : new CompoundTag();
	}

	static Optional<ListTag> list(CompoundTag tag, String key) {
		Tag value = tag.get(key);
		return value instanceof ListTag list ? Optional.of(list) : Optional.empty();
	}

	static Optional<CompoundTag> listCompound(ListTag list, int index) {
		if (index < 0 || index >= list.size()) {
			return Optional.empty();
		}

		Tag value = list.get(index);
		return value instanceof CompoundTag compound ? Optional.of(compound) : Optional.empty();
	}

	static CompoundTag listCompoundOrEmpty(ListTag list, int index) {
		return listCompound(list, index).orElseGet(CompoundTag::new);
	}

	static Set<Map.Entry<String, Tag>> entries(CompoundTag tag) {
		Set<Map.Entry<String, Tag>> entries = new LinkedHashSet<>();

		for (String key : tag.getAllKeys()) {
			entries.add(new AbstractMap.SimpleImmutableEntry<>(key, tag.get(key)));
		}

		return entries;
	}
}
