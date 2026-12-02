package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Config;
import net.blafteam.blafcraft_lb.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class StationBlock extends Block {
    public enum Kind { PURIFIER, MILL, LIFT }
    private final Kind kind;

    public StationBlock(Kind kind) {
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(kind == Kind.LIFT ? -1 : 3.0f)
            .noOcclusion().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 12 : 3));
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.LIT);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (kind == Kind.LIFT && (held.is(Content.SCOUT.get()) || held.is(Content.FREIGHT.get()))) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (kind == Kind.PURIFIER && held.is(Content.CRYSTAL.get())) {
            if (level instanceof ServerLevel server) {
                Season data = Season.get(server);
                data.fuel(pos, server.getGameTime(), Config.FUEL_SECONDS.get());
                held.consume(1, player);
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
                server.scheduleTick(pos, this, 20);
                player.displayClientMessage(Component.translatable("fog.purifier_charge", data.fuelSeconds(pos, server.getGameTime())), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (kind == Kind.MILL && (held.is(Items.RAW_COPPER) || held.is(Items.RAW_IRON))) {
            if (player instanceof ServerPlayer operator) process(operator, held, pos);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (kind == Kind.LIFT && held.is(Content.CRYSTAL.get()) && level.dimension() == Season.WORLD
                && pos.equals(new BlockPos(0, ExpeditionMap.LOWER_CITY + 1, 2))) {
            if (level instanceof ServerLevel server && Season.get(server).advance(server, Season.Chapter.BEDROCK)) {
                held.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private void process(ServerPlayer player, ItemStack ore, BlockPos pos) {
        var inventory = player.getInventory();
        int fuelSlot = inventory.findSlotMatchingItem(Content.CRYSTAL.toStack());
        if (fuelSlot < 0 && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("fog.mill_fuel"), true);
            return;
        }
        var product = ore.is(Items.RAW_IRON) ? Items.IRON_INGOT : Items.COPPER_INGOT;
        if (fuelSlot >= 0) inventory.getItem(fuelSlot).consume(1, player);
        ore.consume(1, player);
        Equipment.give(player, new ItemStack(product, 2));
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.15, 0.2, 0.15, 0.03);
        if (level.dimension() == Season.WORLD) Season.get(level).advance(level, Season.Chapter.SATURATION);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer operator) {
            switch (kind) {
                case LIFT -> Travel.lift(operator, pos);
                case MILL -> player.displayClientMessage(Component.translatable("fog.mill_hint"), true);
                case PURIFIER -> player.displayClientMessage(Component.translatable("fog.purifier_charge",
                    Season.get(operator.serverLevel()).fuelSeconds(pos, level.getGameTime())), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind != Kind.PURIFIER) return;
        if (Season.get(level).fuelSeconds(pos, level.getGameTime()) > 0) level.scheduleTick(pos, this, 20);
        else level.setBlock(pos, state.setValue(BlockStateProperties.LIT, false), Block.UPDATE_ALL);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (kind == Kind.PURIFIER && !next.is(this) && level instanceof ServerLevel server) Season.get(server).removeFilter(pos);
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BlockStateProperties.LIT)) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + 1,
                pos.getZ() + random.nextDouble(), 0, 0.03, 0);
        }
    }
}
