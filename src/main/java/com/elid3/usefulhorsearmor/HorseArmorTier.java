package com.elid3.usefulhorsearmor;

import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum HorseArmorTier {
    NONE(0, 0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0),
    LEATHER(1, 12, 8, 5, 0.05, 0.0, 0.0, 0.0, 0.0),
    IRON(2, 13, 12, 7, 0.08, 0.25, 0.20, 4.0, 0.0),
    GOLD(3, 14, 16, 10, 0.15, 0.50, 0.10, 4.0, 0.08),
    DIAMOND(4, 15, 24, 14, 0.12, 1.00, 0.40, 8.0, 0.12);

    private final int slotsPerSide;
    private final int lightLevel;
    private final int beamLength;
    private final int haloRadius;
    private final double speedBonus;
    private final double stepBonus;
    private final double knockbackBonus;
    private final double healthBonus;
    private final double jumpBonus;

    HorseArmorTier(int slotsPerSide, int lightLevel, int beamLength, int haloRadius,
            double speedBonus, double stepBonus, double knockbackBonus, double healthBonus, double jumpBonus) {
        this.slotsPerSide = slotsPerSide;
        this.lightLevel = lightLevel;
        this.beamLength = beamLength;
        this.haloRadius = haloRadius;
        this.speedBonus = speedBonus;
        this.stepBonus = stepBonus;
        this.knockbackBonus = knockbackBonus;
        this.healthBonus = healthBonus;
        this.jumpBonus = jumpBonus;
    }

    public static HorseArmorTier of(Horse horse) {
        ItemStack armor = horse.getBodyArmorItem();
        if (armor.is(Items.DIAMOND_HORSE_ARMOR)) return DIAMOND;
        if (armor.is(Items.GOLDEN_HORSE_ARMOR)) return GOLD;
        if (armor.is(Items.IRON_HORSE_ARMOR)) return IRON;
        if (armor.is(Items.LEATHER_HORSE_ARMOR)) return LEATHER;
        return NONE;
    }

    public int slotsPerSide() { return slotsPerSide; }
    public int totalSlots() { return slotsPerSide * 2; }
    public int lightLevel() { return lightLevel; }
    public int beamLength() { return beamLength; }
    public int haloRadius() { return haloRadius; }
    public double speedBonus() { return speedBonus; }
    public double stepBonus() { return stepBonus; }
    public double knockbackBonus() { return knockbackBonus; }
    public double healthBonus() { return healthBonus; }
    public double jumpBonus() { return jumpBonus; }
}
