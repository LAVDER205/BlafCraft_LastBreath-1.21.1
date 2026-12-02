package net.blafteam.blafcraft_lb;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Баланс сервера. Для таймеров используем секунды игрового времени. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.IntValue MASK_SECONDS = seconds("maskCapacity", 180);
    public static final ModConfigSpec.IntValue FUEL_SECONDS = seconds("secondsPerCrystal", 60);
    public static final ModConfigSpec.IntValue EXPOSURE = seconds("secondsBeforeVision", 15);
    public static final ModConfigSpec.IntValue PURIFIER_RADIUS = BUILDER.defineInRange("purifierRadius", 9, 2, 24);
    public static final ModConfigSpec.IntValue SCOUT_CAPACITY = seconds("surveyCoreCapacity", 240);
    public static final ModConfigSpec.IntValue HAULER_CAPACITY = seconds("inductionCoreCapacity", 360);
    public static final ModConfigSpec.IntValue GROWTH_SECONDS = seconds("bedrockGrowthDelay", 45);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private static ModConfigSpec.IntValue seconds(String name, int initial) {
        return BUILDER.defineInRange(name, initial, 1, 36000);
    }

    private Config() {}
}
