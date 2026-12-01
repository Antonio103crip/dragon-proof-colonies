package com.dragonproofcolonies;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("If true, Ice and Fire dragons (and other Ice and Fire block-breakers such as",
                    "trolls and cyclopes) cannot break, burn, freeze or blow up blocks inside a",
                    "MineColonies colony. Outside colonies they behave exactly as before.")
            .define("protectColonies", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
