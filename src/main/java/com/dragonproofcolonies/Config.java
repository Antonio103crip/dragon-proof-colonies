package com.dragonproofcolonies;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Dragon hunter's lodge: a MineColonies building that scares wild dragons away from the colony.")
                .push("lodge");
    }

    public static final ModConfigSpec.BooleanValue REPEL_DRAGONS = BUILDER
            .comment("If true, a colony with a built dragon hunter's lodge (level 1+) scares off wild dragons:",
                    "they drop their target, stop breathing fire and fly away from the colony.")
            .define("repelDragons", true);

    public static final ModConfigSpec.IntValue BUFFER_PER_LEVEL = BUILDER
            .comment("How far beyond the colony border (in blocks) a dragon gets scared, per lodge level.",
                    "Level 1 = this value, level 5 = five times this value.")
            .defineInRange("bufferPerLevel", 16, 0, 64);

    public static final ModConfigSpec.IntValue NEST_RADIUS = BUILDER
            .comment("A dragon within this many blocks of its own roost or cave is defending its home and is NOT scared.")
            .defineInRange("nestRadius", 64, 0, 512);

    public static final ModConfigSpec.IntValue SCARED_SECONDS = BUILDER
            .comment("How long a scared dragon keeps fleeing and ignores targets.")
            .defineInRange("scaredSeconds", 45, 5, 600);

    public static final ModConfigSpec.IntValue FLEE_DISTANCE = BUILDER
            .comment("How far past the scare zone a scared dragon flies before calming down.")
            .defineInRange("fleeDistance", 96, 16, 512);

    static {
        BUILDER.pop();
        BUILDER.comment("Older, blunter protection: dragons simply cannot break blocks inside any colony,",
                        "lodge or no lodge. Off by default; the lodge is the intended way to protect a colony.")
                .push("legacy");
    }

    public static final ModConfigSpec.BooleanValue LEGACY_BLOCK_PROTECTION = BUILDER
            .comment("If true, Ice and Fire dragons (and trolls, cyclopes, death worms) cannot break, burn,",
                    "freeze or blow up blocks inside any MineColonies colony.")
            .define("protectColonyBlocks", false);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
