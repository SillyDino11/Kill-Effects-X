package com.killeffectsx;

public enum EffectType {
    NONE("None"),
    LIGHTNING("Lightning Strike"),
    BEACON_LASER("Beacon Laser"),
    BAN_HAMMER("Ban Hammer"),
    TNT("TNT"),
    FIREWORKS("Fireworks"),
    SOUL_RELEASE("Soul Release"),
    BLOOD_BURST("Blood Burst"),
    VOID_SWIRL("Void Implosion"),
    METEOR("Meteor Strike"),
    TOTEM_POP("Totem Pop");

    public final String label;

    EffectType(String label) {
        this.label = label;
    }

    public EffectType next(int dir) {
        EffectType[] v = values();
        return v[Math.floorMod(ordinal() + dir, v.length)];
    }
}
