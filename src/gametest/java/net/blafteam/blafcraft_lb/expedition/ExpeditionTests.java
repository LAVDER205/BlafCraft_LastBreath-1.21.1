package net.blafteam.blafcraft_lb.expedition;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.blafteam.blafcraft_lb.*;
import net.blafteam.blafcraft_lb.puppet.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(BlafCraft_LB.MODID)
@PrefixGameTestTemplate(false)
public final class ExpeditionTests {
    @GameTest(template = "empty")
    public static void fuelSurvivesSaveAndExpires(GameTestHelper test) {
        var state = new Season();
        var pos = new BlockPos(1, 10, 1);
        state.fuel(pos, 100, 10);
        state.fuel(pos, 180, 5);
        var loaded = Season.load(state.save(new CompoundTag(), test.getLevel().registryAccess()), test.getLevel().registryAccess());
        test.assertTrue(loaded.fuelSeconds(pos, 180) == 11, "A second crystal must extend remaining fuel");
        test.assertTrue(loaded.cleanAir(pos.east(2), 399), "Nearby players share protection");
        test.assertTrue(!loaded.cleanAir(pos, 400), "Protection must expire at the stored tick");
        loaded.removeFilter(pos);
        test.assertTrue(!loaded.cleanAir(pos, 180), "Breaking the machine must clear the zone");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void puppetKeepsOwnerCargoAndCore(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        var pilot = FakePlayerFactory.getMinecraft(level);
        var before = Content.PUPPET.get().create(level);
        before.assemble(pilot.getUUID(), true, true);
        before.cargo().addItem(new ItemStack(Items.COPPER_INGOT, 12));
        test.assertTrue(before.spendAbility(), "Charged core should work");
        test.assertTrue(!before.spendAbility(), "Core must respect cooldown");
        var after = Content.PUPPET.get().create(level);
        after.load(before.saveWithoutId(new CompoundTag()));
        test.assertTrue(after.owns(pilot) && after.freight() && after.induction(), "Lost owner, chassis or core on load");
        test.assertTrue(after.cargo().getContainerSize() == 9 && after.cargo().countItem(Items.COPPER_INGOT) == 12, "Lost cargo");
        test.assertTrue(after.mana() == Config.HAULER_CAPACITY.get() - 5, "Lost mana on load");
        test.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void expeditionFromRefugeToFissure(GameTestHelper test) {
        test.assertTrue(GameTestHooks.isGametestServer(), "Run in the disposable GameTest world");
        var level = test.getLevel().getServer().getLevel(Season.WORLD);
        test.assertTrue(level != null, "Season dimension missing");
        // Мир принадлежит тесту: каждый запуск проходит маршрут с первого этапа.
        var season = new Season();
        level.getDataStorage().set("blafcraft_season", season);
        season.survey(level);
        int y = season.surfaceY() + 1;
        var pilot = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ShaftOperator")) {
            @Override public void teleportTo(ServerLevel target, double x, double y, double z, float yaw, float pitch) {
                // FakePlayer игнорирует сетевое перемещение; здесь применяем точку назначения лифта.
                test.assertTrue(target == level, "Lift left the season dimension");
                moveTo(x, y, z, yaw, pitch);
            }
        };
        pilot.setPos(0.5, ExpeditionMap.SANCTUARY + 1, 0.5);
        test.assertTrue(!FogExposure.polluted(pilot, season), "The starter refuge should be clear");
        Travel.lift(pilot, new BlockPos(0, ExpeditionMap.SANCTUARY + 1, 2));
        test.assertTrue(pilot.getBlockY() == y && FogExposure.polluted(pilot, season), "Surface lift or fog failed");
        pilot.setItemSlot(EquipmentSlot.HEAD, Content.MASK.toStack());
        FogExposure.tick(pilot);
        test.assertTrue(Equipment.charge(pilot.getItemBySlot(EquipmentSlot.HEAD)) == Config.MASK_SECONDS.get() - 1, "Mask did not consume mana");

        var refill = Content.CRYSTAL.toStack();
        Equipment.recharge(pilot, refill);
        test.assertTrue(refill.isEmpty() && Equipment.charge(pilot.getItemBySlot(EquipmentSlot.HEAD)) == Config.MASK_SECONDS.get(), "Mask refill failed");
        var camp = new BlockPos(-7, y, 0);
        level.setBlockAndUpdate(camp, Content.PURIFIER.get().defaultBlockState());
        use(pilot, camp, Content.CRYSTAL.toStack());
        test.assertTrue(!FogExposure.polluted(pilot, season), "A powered camp did not clear the fog");
        level.removeBlock(camp, false);
        test.assertTrue(FogExposure.polluted(pilot, season), "A removed purifier left a ghost zone");
        pilot.getInventory().setItem(10, Content.CRYSTAL.toStack());
        use(pilot, new BlockPos(ExpeditionMap.WEST_WORKS + 3, y, 3), new ItemStack(Items.RAW_COPPER));
        test.assertTrue(season.chapter() == Season.Chapter.SATURATION, "Mill failed to start saturation");
        test.assertTrue(pilot.getInventory().countItem(Items.COPPER_INGOT) == 2, "Mill output missing");

        pilot.setItemInHand(InteractionHand.OFF_HAND, Content.SURVEY.toStack());
        use(pilot, new BlockPos(0, y, 2), Content.SCOUT.toStack());
        var puppet = level.getEntitiesOfClass(SteamPuppet.class, new AABB(-2, y - 1, -2, 5, y + 3, 4))
            .stream().filter(p -> p.owns(pilot)).findFirst().orElseThrow();
        int linkSlot = -1;
        // Привязанный пульт содержит UUID, поэтому ищем его по предмету, а не по компонентам.
        for (int i = 0; i < pilot.getInventory().getContainerSize(); i++) {
            if (pilot.getInventory().getItem(i).is(Content.LINK.get())) { linkSlot = i; break; }
        }
        test.assertTrue(linkSlot >= 0, "Assembly did not issue a handset");
        pilot.setItemInHand(InteractionHand.MAIN_HAND, pilot.getInventory().removeItemNoUpdate(linkSlot));
        puppet.moveTo(ExpeditionMap.WEST_WORKS + 0.5, y, 1.5);
        PuppetControl.handle(pilot, PuppetControl.Action.SALVAGE);
        test.assertTrue(!puppet.cargo().isEmpty(), "Remote salvage failed");
        puppet.moveTo(2.5, y, 0.5);
        pilot.getPersistentData().remove("blafcraft_next_input");
        PuppetControl.handle(pilot, PuppetControl.Action.UNLOAD);
        test.assertTrue(season.chapter() == Season.Chapter.LOWER_CITY && puppet.cargo().isEmpty(), "Cargo did not unlock lower city");
        use(pilot, new BlockPos(0, ExpeditionMap.LOWER_CITY + 1, 2), Content.CRYSTAL.toStack());
        test.assertTrue(season.chapter() == Season.Chapter.BEDROCK, "Lower shaft failed to power up");
        test.assertTrue(!level.getBlockState(ExpeditionMap.BLOOM).is(Content.BLOOM.get()), "Bloom appeared before the delay");
        var saved = season.save(new CompoundTag(), level.registryAccess());
        saved.putLong("bloomAt", level.getGameTime());
        var reloaded = Season.load(saved, level.registryAccess());
        level.getDataStorage().set("blafcraft_season", reloaded);
        reloaded.growBloom(level);
        test.assertTrue(level.getBlockState(ExpeditionMap.BLOOM).is(Content.BLOOM.get()), "Bloom did not grow after reload");
        pilot.gameMode.destroyBlock(ExpeditionMap.BLOOM);
        test.assertTrue(reloaded.chapter() == Season.Chapter.FISSURE && level.getBlockState(ExpeditionMap.BLOOM.below()).is(Content.FISSURE.get()), "Mining did not open the fissure");
        test.succeed();
    }

    private static void use(ServerPlayer player, BlockPos pos, ItemStack stack) {
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, hit);
    }
}
