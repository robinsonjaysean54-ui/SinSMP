package com.sinsmp;

import org.bukkit.ChatColor;

public enum SinType {
    NONE("None", ChatColor.GRAY),
    GREED("Greed", ChatColor.GOLD),
    PRIDE("Pride", ChatColor.YELLOW),
    ENVY("Envy", ChatColor.GREEN),
    WRATH("Wrath", ChatColor.DARK_RED),
    SLOTH("Sloth", ChatColor.AQUA),
    GLUTTONY("Gluttony", ChatColor.LIGHT_PURPLE),
    LUST("Lust", ChatColor.RED);

    private final String displayName;
    private final ChatColor color;

    SinType(String displayName, ChatColor color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getFormattedName() {
        return color + "" + ChatColor.BOLD + displayName;
    }

    public static SinType fromString(String name) {
        for (SinType type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
