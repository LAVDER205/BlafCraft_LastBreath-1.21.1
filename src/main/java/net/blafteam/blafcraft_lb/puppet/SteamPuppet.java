package net.blafteam.blafcraft_lb.puppet;

import java.util.UUID;
import javax.annotation.Nullable;
import net.blafteam.blafcraft_lb.Config;
import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.expedition.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class SteamPuppet extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FREIGHT = SynchedEntityData.defineId(SteamPuppet.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> INDUCTION = SynchedEntityData.defineId(SteamPuppet.class, EntityDataSerializers.BOOLEAN);
    @Nullable private UUID owner;
    private int mana;
    private SimpleContainer cargo = new SimpleContainer(3);
    private int linkTicks;
    private int runningTicks;
    private long abilityReady;

    public SteamPuppet(EntityType<? extends SteamPuppet> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.32)
            .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FREIGHT, false);
        builder.define(INDUCTION, false);
    }

    public void assemble(UUID owner, boolean freight, boolean induction) {
        this.owner = owner;
        entityData.set(FREIGHT, freight);
        entityData.set(INDUCTION, induction);
        cargo = new SimpleContainer(freight ? 9 : 3);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(freight ? 48 : 24);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(freight ? 0.22 : 0.32);
        setHealth(getMaxHealth());
        mana = capacity();
    }

    public boolean owns(Player player) { return player.getUUID().equals(owner); }
    public boolean freight() { return entityData.get(FREIGHT); }
    public boolean induction() { return entityData.get(INDUCTION); }
    public int capacity() { return induction() ? Config.HAULER_CAPACITY.get() : Config.SCOUT_CAPACITY.get(); }
    public int mana() { return mana; }
    public SimpleContainer cargo() { return cargo; }
    public void keepLink() { linkTicks = 30; }
    public void disconnect() { linkTicks = 0; getNavigation().stop(); }

    public boolean spendAbility() {
        if (mana < 5 || level().getGameTime() < abilityReady) return false;
        mana -= 5;
        abilityReady = level().getGameTime() + 80;
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 9 == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 1.5, getZ(), 0, 0.045, 0);
        } else if (linkTicks > 0) {
            linkTicks--;
            if (mana > 0 && ++runningTicks >= 20) {
                runningTicks = 0;
                mana--;
            }
            if (mana == 0 || linkTicks == 0) getNavigation().stop();
        }
    }

    public void refuel(ServerPlayer player, ItemStack fuel) {
        if (mana < capacity()) {
            mana = Math.min(capacity(), mana + Config.FUEL_SECONDS.get());
            fuel.consume(1, player);
        }
        player.displayClientMessage(Component.translatable("fog.puppet_charge", mana), true);
    }

    public void unload(ServerPlayer player) {
        boolean delivered = !cargo.isEmpty();
        for (int slot = 0; slot < cargo.getContainerSize(); slot++) Equipment.give(player, cargo.removeItemNoUpdate(slot));
        if (delivered && player.level().dimension() == Season.WORLD) {
            Season.get(player.serverLevel()).advance(player.serverLevel(), Season.Chapter.LOWER_CITY);
            player.displayClientMessage(Component.translatable("fog.delivered"), true);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!owns(player)) return InteractionResult.PASS;
        var held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer pilot) {
            if (held.is(Content.CRYSTAL.get())) refuel(pilot, held);
            else if (held.is(Items.COPPER_INGOT) && getHealth() < getMaxHealth()) {
                heal(8);
                held.consume(1, player);
            } else if (held.is(Content.LINK.get())) {
                PuppetControl.bind(held, getUUID());
                PuppetControl.open(pilot, held);
            } else if (held.isEmpty()) unload(pilot);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        Containers.dropContents(level, blockPosition(), cargo);
        spawnAtLocation(Content.GEAR.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("pilot", owner);
        tag.putBoolean("freight", freight());
        tag.putBoolean("induction", induction());
        tag.putInt("mana", mana);
        tag.putInt("runningTicks", runningTicks);
        tag.putLong("abilityReady", abilityReady);
        tag.put("cargo", cargo.createTag(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("pilot") ? tag.getUUID("pilot") : null;
        entityData.set(FREIGHT, tag.getBoolean("freight"));
        entityData.set(INDUCTION, tag.getBoolean("induction"));
        mana = Math.clamp(tag.getInt("mana"), 0, capacity());
        runningTicks = tag.getInt("runningTicks");
        abilityReady = tag.getLong("abilityReady");
        cargo = new SimpleContainer(freight() ? 9 : 3);
        cargo.fromTag(tag.getList("cargo", Tag.TAG_COMPOUND), registryAccess());
    }
}
