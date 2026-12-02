package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Config;
import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

/** Один расчёт на игрока в секунду. Клиент получает только результат и рисует видение. */
public final class FogExposure {
    public static boolean polluted(ServerPlayer player, Season season) {
        var level = player.serverLevel();
        var pos = player.blockPosition();
        if (season.cleanAir(pos, level.getGameTime())) return false;
        int y = pos.getY();
        if (y >= season.surfaceY() - 8 || level.canSeeSky(pos)) return true;
        if (!season.has(Season.Chapter.SATURATION) || y < ExpeditionMap.BEDROCK + 8) return false;
        if (y >= ExpeditionMap.SANCTUARY || season.has(Season.Chapter.LOWER_CITY) && y >= -8) return true;
        // В закрытых глубоких галереях остаются локальные карманы насыщенного воздуха.
        for (BlockPos probe : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            var stone = level.getBlockState(probe);
            if (stone.is(Content.VEIN.get()) || stone.is(Content.CLUSTER.get())) return true;
        }
        return false;
    }

    public static void tick(ServerPlayer player) {
        Season season = Season.get(player.serverLevel());
        boolean fog = polluted(player, season);
        var mask = player.getItemBySlot(EquipmentSlot.HEAD);
        int charge = mask.is(Content.MASK.get()) ? Equipment.charge(mask) : -1;
        boolean vulnerable = !player.isCreative() && !player.isSpectator() && !player.isDeadOrDying();
        boolean exposed = fog && vulnerable && charge <= 0;
        if (fog && vulnerable && charge > 0) Equipment.setCharge(mask, --charge);
        CompoundTag data = player.getPersistentData();
        int seconds = exposed ? data.getInt("blafcraft_exposure") + 1 : 0;
        int threshold = Config.EXPOSURE.get();
        int vision = 0;
        if (seconds == threshold) data.putLong("blafcraft_vision_pos", player.blockPosition().asLong());
        if (seconds >= threshold && seconds < threshold + 3) vision = seconds - threshold + 1;
        if (seconds >= threshold + 3) {
            // Силуэт атакует место, где появился. За три секунды игрок может отойти или очистить воздух.
            BlockPos target = BlockPos.of(data.getLong("blafcraft_vision_pos"));
            if (player.blockPosition().closerThan(target, 3)) player.hurt(player.damageSources().magic(), 4);
            seconds = 0;
        }
        data.putInt("blafcraft_exposure", seconds);
        ExpeditionNetwork.air(player, fog, charge, vision);
    }

    private FogExposure() {}
}
