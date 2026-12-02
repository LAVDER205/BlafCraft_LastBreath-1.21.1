package net.blafteam.blafcraft_lb.expedition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Travel {
    public static void cross(ServerPlayer player) {
        var server = player.server;
        var current = player.serverLevel();
        if (current.dimension() == Level.OVERWORLD) {
            ServerLevel target = server.getLevel(Season.WORLD);
            if (target == null) return;
            Season.get(target).survey(target);
            player.getPersistentData().putLong("blafcraft_return", player.blockPosition().asLong());
            arrive(player, target, new BlockPos(0, ExpeditionMap.SANCTUARY + 1, 0));
        } else if (current.dimension() == Season.WORLD) {
            // Выход только из убежища: журнал не позволяет сбежать от нападения на поверхности.
            if (!player.blockPosition().closerThan(new BlockPos(0, ExpeditionMap.SANCTUARY + 1, 0), 10)) {
                player.displayClientMessage(Component.translatable("fog.return_at_home"), true);
                return;
            }
            var home = server.overworld();
            var tag = player.getPersistentData();
            BlockPos pos = tag.contains("blafcraft_return") ? BlockPos.of(tag.getLong("blafcraft_return")) : home.getSharedSpawnPos();
            arrive(player, home, pos);
        }
    }

    public static void lift(ServerPlayer player, BlockPos station) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Season.WORLD || station.getX() != 0 || station.getZ() != 2) return;
        Season season = Season.get(level);
        int[] floors = {season.surfaceY(), ExpeditionMap.SANCTUARY, ExpeditionMap.LOWER_CITY, ExpeditionMap.BEDROCK};
        int active = season.has(Season.Chapter.BEDROCK) ? 4 : season.has(Season.Chapter.LOWER_CITY) ? 3 : 2;
        for (int index = 0; index < active; index++) {
            if (station.getY() == floors[index] + 1) {
                int next = Math.floorMod(index + (player.isShiftKeyDown() ? -1 : 1), active);
                arrive(player, level, new BlockPos(0, floors[next] + 1, 0));
                return;
            }
        }
    }

    private static void arrive(ServerPlayer player, ServerLevel level, BlockPos landing) {
        // Площадка могла измениться, пока игрок был в вылазке. Ищем свободное место рядом.
        level.getChunkAt(landing);
        for (var candidate : BlockPos.spiralAround(landing, 2, Direction.EAST, Direction.SOUTH)) {
            Vec3 pos = Vec3.atBottomCenterOf(candidate);
            var box = player.getDimensions(Pose.STANDING).makeBoundingBox(pos);
            if (!level.getWorldBorder().isWithinBounds(candidate) || !level.noCollision(player, box)) continue;
            player.teleportTo(level, pos.x, pos.y, pos.z, player.getYRot(), 0);
            player.fallDistance = 0;
            level.playSound(null, candidate, net.minecraft.sounds.SoundEvents.CHAIN_PLACE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.65f);
            return;
        }
        player.displayClientMessage(Component.translatable("fog.landing_blocked"), true);
    }

    private Travel() {}
}
