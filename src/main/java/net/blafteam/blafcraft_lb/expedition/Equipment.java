package net.blafteam.blafcraft_lb.expedition;

import net.blafteam.blafcraft_lb.Config;
import net.blafteam.blafcraft_lb.Content;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class Equipment {
    private static final String CHARGE = "filter_seconds";

    // Отсутствующий компонент означает новый, полностью заряженный фильтр.
    public static int charge(ItemStack mask) {
        var data = mask.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!data.contains(CHARGE)) return Config.MASK_SECONDS.get();
        return Math.clamp(data.copyTag().getInt(CHARGE), 0, Config.MASK_SECONDS.get());
    }

    public static void setCharge(ItemStack mask, int seconds) {
        CustomData.update(DataComponents.CUSTOM_DATA, mask, tag -> tag.putInt(CHARGE, seconds));
    }

    public static void recharge(ServerPlayer player, ItemStack fuel) {
        ItemStack mask = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!mask.is(Content.MASK.get())) return;
        int old = charge(mask);
        int next = Math.min(Config.MASK_SECONDS.get(), old + Config.FUEL_SECONDS.get());
        if (next > old) {
            setCharge(mask, next);
            fuel.consume(1, player);
        }
        player.displayClientMessage(Component.translatable("fog.mask_charge", next), true);
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private Equipment() {}
}
