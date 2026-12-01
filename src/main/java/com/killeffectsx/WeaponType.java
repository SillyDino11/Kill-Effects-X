package com.killeffectsx;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;

public enum WeaponType {
    SWORD("Sword"),
    AXE("Axe"),
    MACE("Mace"),
    BOW("Bow"),
    CROSSBOW("Crossbow"),
    TRIDENT("Trident"),
    SPEAR("Spear"),
    OTHER("Other");

    public final String label;

    WeaponType(String label) {
        this.label = label;
    }

    public static WeaponType fromStack(ItemStack s) {
        if (isSpear(s)) return SPEAR;
        if (s.isOf(Items.MACE)) return MACE;
        if (s.isOf(Items.BOW)) return BOW;
        if (s.isOf(Items.CROSSBOW)) return CROSSBOW;
        if (s.isOf(Items.TRIDENT)) return TRIDENT;
        if (s.isIn(ItemTags.SWORDS)) return SWORD;
        if (s.isIn(ItemTags.AXES)) return AXE;
        return OTHER;
    }

    /** 1.21.11 spears (wooden_spear ... netherite_spear), matched by item id so no tag is needed. */
    public static boolean isSpear(ItemStack s) {
        return !s.isEmpty() && Registries.ITEM.getId(s.getItem()).getPath().endsWith("_spear");
    }
}
