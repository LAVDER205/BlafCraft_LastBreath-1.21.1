package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Content;
import net.minecraft.commands.Commands;
import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.puppet.SteamPuppet;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.*;

public final class ExpeditionEvents {
    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Player.PERSISTED_NBT_TAG переживает смерть; стартовый комплект выдаётся один раз.
        player.awardRecipes(player.server.getRecipeManager().getRecipes().stream()
            .filter(recipe -> recipe.id().getNamespace().equals(BlafCraft_LB.MODID)).toList());
        var root = player.getPersistentData();
        var permanent = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!permanent.getBoolean("blafcraft_outfitted")) {
            Equipment.give(player, Content.JOURNAL.toStack());
            Equipment.give(player, Content.MASK.toStack());
            Equipment.give(player, new ItemStack(Content.CRYSTAL.get(), 3));
            Equipment.give(player, new ItemStack(Items.STONE_PICKAXE));
            Equipment.give(player, new ItemStack(Items.RAW_COPPER, 2));
            permanent.putBoolean("blafcraft_outfitted", true);
            root.put(Player.PERSISTED_NBT_TAG, permanent);
            player.sendSystemMessage(Component.translatable("fog.welcome"));
        }
    }

    @SubscribeEvent
    public void undead(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Season.WORLD
                && event.getEntity() instanceof Zombie zombie) {
            zombie.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(zombie, SteamPuppet.class, true));
        }
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().remove("blafcraft_exposure");
            player.getPersistentData().remove("blafcraft_next_input");
        }
    }

    @SubscribeEvent
    public void playerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Season.WORLD
                && player.tickCount % 20 == 0) FogExposure.tick(player);
    }

    @SubscribeEvent
    public void levelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 20 == 0 && level.dimension() == Season.WORLD) {
            var season = Season.get(level);
            season.expireFilters(level.getGameTime());
            season.growBloom(level);
        }
    }

    @SubscribeEvent
    public void recharge(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Content.CRYSTAL.get()) || !event.getEntity().isShiftKeyDown()) return;
        if (event.getEntity() instanceof ServerPlayer player) Equipment.recharge(player, event.getItemStack());
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lastbreath")
            .then(Commands.literal("journal").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                if (!player.getInventory().contains(Content.JOURNAL.toStack())) Equipment.give(player, Content.JOURNAL.toStack());
                return 1;
            }))
            .then(Commands.literal("chapter").executes(ctx -> {
                var level = ctx.getSource().getServer().getLevel(Season.WORLD);
                if (level == null) return 0;
                ctx.getSource().sendSuccess(() -> Component.translatable("fog.chapter." + Season.get(level).chapter().ordinal()), false);
                return 1;
            }).then(Commands.literal("next").requires(source -> source.hasPermission(2)).executes(ctx -> {
                var level = ctx.getSource().getServer().getLevel(Season.WORLD);
                if (level == null) return 0;
                var season = Season.get(level);
                var chapters = Season.Chapter.values();
                int next = season.chapter().ordinal() + 1;
                // Финал всегда принадлежит игроку, который первым добудет нарост.
                if (next >= Season.Chapter.FISSURE.ordinal()) return 0;
                return season.advance(level, chapters[next]) ? 1 : 0;
            }))));
    }
}
