package com.megumihand;

import net.minecraft.network.chat.Component;

/**
 * Every technique the hand can cast. Cooldowns are in ticks (20 ticks = 1 second).
 */
public enum Move {
    DIVINE_DOGS("divine_dogs", 400),
    NUE("nue", 240),
    TOAD("toad", 160),
    MAX_ELEPHANT("max_elephant", 360),
    RABBIT_ESCAPE("rabbit_escape", 280),
    WELLS_ABYSS("wells_abyss", 440),
    LURKING_SHADOW("lurking_shadow", 200),
    MAHORAGA("mahoraga", 2000),
    CHIMERA_SHADOW_GARDEN("chimera_shadow_garden", 3000);

    private final String id;
    private final int cooldownTicks;

    Move(String id, int cooldownTicks) {
        this.id = id;
        this.cooldownTicks = cooldownTicks;
    }

    public String id() {
        return id;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public Component displayName() {
        return Component.translatable("move." + MegumiHandMod.MODID + "." + id);
    }

    public Move next() {
        Move[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static Move byIndex(int index) {
        Move[] all = values();
        return all[Math.floorMod(index, all.length)];
    }
}
