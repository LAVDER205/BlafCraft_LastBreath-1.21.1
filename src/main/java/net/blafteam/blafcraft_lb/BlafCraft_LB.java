package net.blafteam.blafcraft_lb;

import net.blafteam.blafcraft_lb.expedition.ExpeditionEvents;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork;
import net.blafteam.blafcraft_lb.puppet.SteamPuppet;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@Mod(BlafCraft_LB.MODID)
public final class BlafCraft_LB {
    public static final String MODID = "blafcraft_lb";

    public BlafCraft_LB(IEventBus bus, ModContainer container) {
        Content.register(bus);
        bus.addListener(ExpeditionNetwork::register);
        bus.addListener(this::attributes);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        NeoForge.EVENT_BUS.register(new ExpeditionEvents());
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(Content.PUPPET.get(), SteamPuppet.attributes().build());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
