package net.blafteam.blafcraft_lb.puppet;

import java.util.UUID;
import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.expedition.*;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class PuppetControl {
    public enum Action { POLL, NORTH, EAST, SOUTH, WEST, SALVAGE, ABILITY, UNLOAD, FUEL, CLOSE }
    public static final int GRID = 15;
    private static final int RANGE = 80;

    public static void assemble(ServerPlayer pilot, ItemStack frame, boolean freight) {
        ServerLevel level = pilot.serverLevel();
        if (level.dimension() != Season.WORLD) return;
        ItemStack core = pilot.getOffhandItem();
        boolean induction = core.is(Content.INDUCTION.get());
        if (!induction && !core.is(Content.SURVEY.get())) {
            tell(pilot, "fog.need_core");
            return;
        }
        var puppet = Content.PUPPET.get().create(level);
        if (puppet == null) return;
        int floor = Season.get(level).surfaceY();
        puppet.assemble(pilot.getUUID(), freight, induction);
        puppet.moveTo(2.5, floor + 1, 0.5, 90, 0);
        if (!level.noCollision(puppet) || !level.addFreshEntity(puppet)) {
            tell(pilot, "fog.dock_blocked");
            return;
        }
        frame.consume(1, pilot);
        core.consume(1, pilot);
        var link = Content.LINK.toStack();
        bind(link, puppet.getUUID());
        Equipment.give(pilot, link);
        tell(pilot, "fog.assembled");
    }

    static void bind(ItemStack link, UUID uuid) {
        CustomData.update(DataComponents.CUSTOM_DATA, link, tag -> tag.putUUID("puppet", uuid));
    }

    private static SteamPuppet find(ServerPlayer pilot, ItemStack link) {
        if (!link.is(Content.LINK.get()) || pilot.level().dimension() != Season.WORLD) return null;
        var tag = link.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.hasUUID("puppet")) return null;
        var entity = pilot.serverLevel().getEntity(tag.getUUID("puppet"));
        if (entity instanceof SteamPuppet puppet && puppet.isAlive() && puppet.owns(pilot)
                && Math.hypot(pilot.getX() - puppet.getX(), pilot.getZ() - puppet.getZ()) <= RANGE) return puppet;
        return null;
    }

    public static void open(ServerPlayer pilot, ItemStack link) {
        SteamPuppet puppet = find(pilot, link);
        if (puppet == null) tell(pilot, "fog.no_signal");
        else {
            puppet.keepLink();
            ExpeditionNetwork.console(pilot, puppet, true, radar(pilot.serverLevel(), puppet));
        }
    }

    public static void handle(ServerPlayer pilot, Action action) {
        ItemStack link = pilot.getMainHandItem().is(Content.LINK.get()) ? pilot.getMainHandItem() : pilot.getOffhandItem();
        SteamPuppet puppet = find(pilot, link);
        if (puppet == null) {
            ExpeditionNetwork.lostSignal(pilot);
            return;
        }
        if (action == Action.CLOSE) { puppet.disconnect(); return; }
        var level = pilot.serverLevel();
        long now = level.getGameTime();
        var data = pilot.getPersistentData();
        // Даже при удержании клавиши сервер принимает лишь одну команду за четыре тика.
        String timer = action == Action.POLL ? "blafcraft_next_poll" : "blafcraft_next_input";
        if (data.getLong(timer) > now) return;
        data.putLong(timer, now + 4);
        puppet.keepLink();
        switch (action) {
            case NORTH, EAST, SOUTH, WEST -> {
                if (puppet.mana() > 0) move(puppet, pilot, Direction.valueOf(action.name()));
            }
            case SALVAGE -> { if (puppet.mana() > 0) salvage(level, puppet, 2); }
            case ABILITY -> {
                if (puppet.spendAbility()) {
                    if (puppet.induction()) salvage(level, puppet, 5);
                    else puppet.getPersistentData().putLong("scan_until", now + 200);
                }
            }
            case UNLOAD, FUEL -> serviceAtLift(pilot, puppet, action);
            default -> { }
        }
        ExpeditionNetwork.console(pilot, puppet, false, radar(level, puppet));
    }

    private static void move(SteamPuppet puppet, ServerPlayer pilot, Direction direction) {
        var dest = puppet.blockPosition().relative(direction, 2);
        if (Math.hypot(dest.getX() - pilot.getX(), dest.getZ() - pilot.getZ()) >= RANGE) return;
        // Навигатор отвечает за коллизии, ступени и скорость выбранного корпуса.
        puppet.getNavigation().moveTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 1.2);
    }

    private static void serviceAtLift(ServerPlayer pilot, SteamPuppet puppet, Action action) {
        if (Math.hypot(puppet.getX(), puppet.getZ()) > 5 || Math.hypot(pilot.getX(), pilot.getZ()) > 5) {
            tell(pilot, "fog.need_dock");
            return;
        }
        if (action == Action.UNLOAD) puppet.unload(pilot);
        else {
            int slot = pilot.getInventory().findSlotMatchingItem(Content.CRYSTAL.toStack());
            if (slot >= 0) puppet.refuel(pilot, pilot.getInventory().getItem(slot));
            else tell(pilot, "fog.mill_fuel");
        }
    }

    private static void salvage(ServerLevel level, SteamPuppet puppet, int radius) {
        BlockPos center = puppet.blockPosition();
        var cargo = puppet.cargo();
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(radius))) {
            ItemStack rest = cargo.addItem(drop.getItem());
            if (rest.isEmpty()) drop.discard();
            else drop.setItem(rest);
        }
        // Только два сезонных тайника. Содержимое личных сундуков игроков пульт не трогает.
        for (int x : new int[]{ExpeditionMap.WEST_WORKS, ExpeditionMap.EAST_DEPOT}) {
            BlockPos cache = new BlockPos(x, Season.get(level).surfaceY() + 1, 2);
            if (!center.closerThan(cache, radius + 0.5) || !(level.getBlockEntity(cache) instanceof Container box)) continue;
            for (int slot = 0; slot < box.getContainerSize(); slot++) {
                box.setItem(slot, cargo.addItem(box.getItem(slot)));
            }
            box.setChanged();
        }
    }

    private static String radar(ServerLevel level, SteamPuppet puppet) {
        var grid = new StringBuilder(GRID * GRID);
        var center = puppet.blockPosition();
        boolean scanning = puppet.getPersistentData().getLong("scan_until") > level.getGameTime();
        for (int dz = -GRID / 2; dz <= GRID / 2; dz++) {
            for (int dx = -GRID / 2; dx <= GRID / 2; dx++) {
                var pos = center.offset(dx, 0, dz);
                var state = level.getBlockState(pos);
                char tile = '.';
                if (!state.getCollisionShape(level, pos).isEmpty()) tile = '#';
                if (!level.getFluidState(pos).isEmpty()) tile = '~';
                if (state.is(Content.LIFT.get())) tile = 'L';
                if (state.is(Blocks.BARREL) && (scanning || Math.abs(dx) + Math.abs(dz) <= 3)) tile = 'C';
                grid.append(tile);
            }
        }
        return grid.toString();
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private PuppetControl() {}
}
