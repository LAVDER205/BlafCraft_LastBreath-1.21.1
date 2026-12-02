package net.blafteam.blafcraft_lb;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.blafteam.blafcraft_lb.expedition.GearItem;
import net.blafteam.blafcraft_lb.expedition.StationBlock;
import net.blafteam.blafcraft_lb.puppet.SteamPuppet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Content {
    private static final String ID = BlafCraft_LB.MODID;
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister<ArmorMaterial> ARMOR = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredItem<Item> CRYSTAL = simple("mana_crystal");
    public static final DeferredItem<Item> GEAR = simple("brass_gear");
    public static final DeferredItem<Item> SURVEY = simple("survey_core");
    public static final DeferredItem<Item> INDUCTION = simple("induction_core");
    public static final DeferredItem<GearItem> SCOUT = gear("scout_frame", GearItem.Kind.SCOUT);
    public static final DeferredItem<GearItem> FREIGHT = gear("freight_frame", GearItem.Kind.FREIGHT);
    public static final DeferredItem<GearItem> JOURNAL = gear("field_journal", GearItem.Kind.JOURNAL);
    public static final DeferredItem<GearItem> LINK = gear("puppet_link", GearItem.Kind.LINK);
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> FILTER = ARMOR.register("filter", () ->
        new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, 1), 0, SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(BlafCraft_LB.id("filter"))), 0, 0));
    public static final DeferredItem<ArmorItem> MASK = ITEMS.register("breathing_mask",
        () -> new ArmorItem(FILTER, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<StationBlock> PURIFIER = station("purifier", StationBlock.Kind.PURIFIER);
    public static final DeferredBlock<StationBlock> MILL = station("steam_mill", StationBlock.Kind.MILL);
    public static final DeferredBlock<StationBlock> LIFT = station("shaft_lift", StationBlock.Kind.LIFT);
    public static final DeferredBlock<Block> VEIN = block("mana_vein", () -> new Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).requiresCorrectToolForDrops().lightLevel(s -> 5)));
    public static final DeferredBlock<Block> CLUSTER = block("mana_cluster", () -> new AmethystClusterBlock(
        9, 3, BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).lightLevel(s -> 9)));
    public static final DeferredBlock<Block> BLOOM = block("bedrock_bloom", net.blafteam.blafcraft_lb.expedition.BedrockBloom::new);
    public static final DeferredBlock<Block> FISSURE = block("bedrock_fissure", () -> new Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).lightLevel(s -> 11)));

    public static final DeferredHolder<EntityType<?>, EntityType<SteamPuppet>> PUPPET = ENTITIES.register("steam_puppet",
        () -> EntityType.Builder.of(SteamPuppet::new, MobCategory.MISC).sized(0.85f, 1.62f)
            .clientTrackingRange(10).build(ID + ":steam_puppet"));

    static {
        TABS.register("expedition", () -> CreativeModeTab.builder()
            .title(Component.translatable("tab.blafcraft_lb.expedition")).icon(JOURNAL::toStack)
            .displayItems((params, output) -> ITEMS.getEntries().forEach(entry -> output.accept(entry.get()))).build());
    }

    private static DeferredItem<Item> simple(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    private static DeferredItem<GearItem> gear(String name, GearItem.Kind kind) {
        return ITEMS.register(name, () -> new GearItem(kind));
    }

    private static DeferredBlock<StationBlock> station(String name, StationBlock.Kind kind) {
        return block(name, () -> new StationBlock(kind));
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Supplier<T> supplier) {
        DeferredBlock<T> entry = BLOCKS.register(name, supplier);
        ITEMS.registerSimpleBlockItem(entry);
        return entry;
    }

    static void register(IEventBus bus) {
        ARMOR.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }

    private Content() {}
}
