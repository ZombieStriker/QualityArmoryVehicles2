package me.zombie_striker.qav.util;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

public final class YamlUtil {

	private YamlUtil() {
	}

	/**
	 * @return the values of a section, with the sections inside it converted to maps too
	 */
	public static @NotNull Map<String, Object> toMap(@NotNull ConfigurationSection section) {
		Map<String, Object> map = new LinkedHashMap<>();
		for (String key : section.getKeys(false)) {
			Object value = section.get(key);
			map.put(key, value instanceof ConfigurationSection ? toMap((ConfigurationSection) value) : value);
		}
		return map;
	}
}
