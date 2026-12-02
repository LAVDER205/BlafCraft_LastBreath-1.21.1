package net.blafteam.blafcraft_lb.expedition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

public final class BedrockBloom extends AmethystClusterBlock {
    public BedrockBloom() {
        super(12, 3, Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).strength(1.5f, 3600000)
            .pushReaction(PushReaction.BLOCK).lightLevel(s -> 12));
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && level.dimension() == Season.WORLD && pos.equals(ExpeditionMap.BLOOM)
                && Season.get(server).advance(server, Season.Chapter.FISSURE)) {
            ExpeditionMap.fracture(server);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX(), pos.getY(), pos.getZ(), 90, 2, 1, 1, 0.12);
            server.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2, 0.55f);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
