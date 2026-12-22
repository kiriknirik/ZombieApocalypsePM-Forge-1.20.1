package com.kiriknirik.zombieapocalypsepm.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SilencerItem extends Item {
    public enum Type { PISTOL, AUTOMATIC, RIFLE }
    public static final String TAG = "ZombieApocalypseSilencer";
    private final Type type;
    public SilencerItem(Properties properties, Type type) { super(properties); this.type = type; }
    public Type getType() { return type; }

    public static boolean isInstalled(ItemStack weapon) {
        return weapon.hasTag() && weapon.getTag().contains(TAG);
    }
    public static String installedType(ItemStack weapon) {
        return isInstalled(weapon) ? weapon.getTag().getString(TAG) : "";
    }
    public static float adjustVolume(ItemStack weapon, float normal) {
        return normal * switch (installedType(weapon)) {
            case "pistol" -> 0.16F;
            case "automatic" -> 0.30F;
            case "rifle" -> 0.48F;
            default -> 1.0F;
        };
    }
    public static double adjustRadius(ItemStack weapon, double normal) {
        return normal * switch (installedType(weapon)) {
            case "pistol" -> 0.18D;
            case "automatic" -> 0.32D;
            case "rifle" -> 0.50D;
            default -> 1.0D;
        };
    }
}