package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork;
import net.blafteam.blafcraft_lb.puppet.PuppetControl;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class GearItem extends Item {
    public enum Kind { JOURNAL, LINK, SCOUT, FREIGHT }
    private final Kind kind;

    public GearItem(Kind kind) {
        super(new Properties().stacksTo(1));
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (kind != Kind.JOURNAL && kind != Kind.LINK) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer pilot) {
            if (kind == Kind.JOURNAL) ExpeditionNetwork.openJournal(pilot);
            else PuppetControl.open(pilot, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (kind != Kind.SCOUT && kind != Kind.FREIGHT) return InteractionResult.PASS;
        if (!context.getLevel().getBlockState(context.getClickedPos()).is(Content.LIFT.get())) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer pilot) {
            PuppetControl.assemble(pilot, context.getItemInHand(), kind == Kind.FREIGHT);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
