package net.blafteam.blafcraft_lb.expedition;

import java.util.HashMap;
import java.util.Map;
import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class Season extends SavedData {
    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION, BlafCraft_LB.id("under_the_fog"));
    public enum Chapter { SORTIES, SATURATION, LOWER_CITY, BEDROCK, FISSURE }

    private Chapter chapter = Chapter.SORTIES;
    private boolean surveyed;
    private int surfaceY;
    private long bloomAt;
    private boolean bloomGrown;
    // Игровое время сохраняется вместе с миром. Выгрузка чанка не продлевает запас топлива.
    private final Map<BlockPos, Long> filters = new HashMap<>();

    public static Season get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(Season::new, Season::load), "blafcraft_season");
    }

    public Chapter chapter() { return chapter; }
    public boolean has(Chapter target) { return chapter.ordinal() >= target.ordinal(); }
    public int surfaceY() { return surfaceY; }

    public void survey(ServerLevel level) {
        if (surveyed) return;
        surfaceY = ExpeditionMap.chooseSurface(level);
        ExpeditionMap.build(level, surfaceY);
        surveyed = true;
        setDirty();
    }

    public boolean advance(ServerLevel level, Chapter next) {
        if (next.ordinal() != chapter.ordinal() + 1) return false;
        chapter = next;
        if (next == Chapter.BEDROCK) bloomAt = level.getGameTime() + 20L * Config.GROWTH_SECONDS.get();
        for (var player : level.players()) {
            player.sendSystemMessage(Component.translatable("fog.chapter." + next.ordinal()));
        }
        setDirty();
        return true;
    }

    public void growBloom(ServerLevel level) {
        if (chapter == Chapter.BEDROCK && !bloomGrown && level.getGameTime() >= bloomAt
                && level.isLoaded(ExpeditionMap.BLOOM)) {
            ExpeditionMap.growBloom(level);
            bloomGrown = true;
            setDirty();
        }
    }

    public void fuel(BlockPos pos, long now, int seconds) {
        long activeUntil = Math.max(filters.getOrDefault(pos, now), now);
        filters.put(pos.immutable(), activeUntil + 20L * seconds);
        setDirty();
    }

    public long fuelSeconds(BlockPos pos, long now) {
        return Math.max(0, filters.getOrDefault(pos, 0L) - now + 19) / 20;
    }

    public boolean cleanAir(BlockPos pos, long now) {
        int radius = Config.PURIFIER_RADIUS.get();
        return filters.entrySet().stream().anyMatch(e -> e.getValue() > now && e.getKey().closerThan(pos, radius + 0.01));
    }

    public void removeFilter(BlockPos pos) {
        if (filters.remove(pos) != null) setDirty();
    }

    public void expireFilters(long now) {
        if (filters.values().removeIf(end -> end <= now)) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("chapter", chapter.ordinal());
        tag.putBoolean("surveyed", surveyed);
        tag.putInt("surfaceY", surfaceY);
        tag.putLong("bloomAt", bloomAt);
        tag.putBoolean("bloomGrown", bloomGrown);
        var list = new ListTag();
        filters.forEach((pos, end) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putLong("end", end);
            list.add(entry);
        });
        tag.put("filters", list);
        return tag;
    }

    static Season load(CompoundTag tag, HolderLookup.Provider registries) {
        var season = new Season();
        season.chapter = Chapter.values()[Math.clamp(tag.getInt("chapter"), 0, Chapter.values().length - 1)];
        season.surveyed = tag.getBoolean("surveyed");
        season.surfaceY = tag.getInt("surfaceY");
        season.bloomAt = tag.getLong("bloomAt");
        season.bloomGrown = tag.getBoolean("bloomGrown");
        for (Tag raw : tag.getList("filters", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            season.filters.put(BlockPos.of(entry.getLong("pos")), entry.getLong("end"));
        }
        return season;
    }
}
