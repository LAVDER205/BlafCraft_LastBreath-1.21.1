package net.blafteam.blafcraft_lb.client;

import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.Content;
import net.blafteam.blafcraft_lb.expedition.Season;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = BlafCraft_LB.MODID, dist = Dist.CLIENT)
public final class ExpeditionClient {
    private static Air reading = new Air(false, -1, 0);
    private static ClientLevel readingWorld;
    private static EnderMan vision;
    private static Vec3 origin, target;
    private static long started;
    private static float mist;

    public ExpeditionClient(IEventBus bus) {
        bus.addListener(this::renderers);
        bus.addListener(this::layers);
        NeoForge.EVENT_BUS.register(this);
    }

    private void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Content.PUPPET.get(), PuppetRenderer::new);
    }

    private void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PuppetModel.LAYER, PuppetModel::mesh);
    }

    public static void journal(Journal packet) {
        Minecraft.getInstance().setScreen(new JournalScreen(packet));
    }

    public static void console(Console packet) {
        var mc = Minecraft.getInstance();
        if (packet.open()) mc.setScreen(new ConsoleScreen(packet));
        else if (mc.screen instanceof ConsoleScreen screen) {
            if (packet.mana() < 0) {
                mc.setScreen(null);
                if (mc.player != null) mc.player.displayClientMessage(Component.translatable("fog.no_signal"), true);
            } else screen.update(packet);
        }
    }

    public static void air(Air packet) {
        var mc = Minecraft.getInstance();
        readingWorld = mc.level;
        reading = packet;
        if (mc.level == null || mc.player == null || packet.vision() == 0) {
            vision = null;
            return;
        }
        if (packet.vision() == 1 || vision == null || vision.level() != mc.level) {
            // Силуэт существует только у пострадавшего и не участвует в физике мира.
            vision = EntityType.ENDERMAN.create(mc.level);
            target = mc.player.position();
            var look = mc.player.getLookAngle();
            origin = target.add(new Vec3(look.x, 0, look.z).normalize().scale(7));
            started = mc.level.getGameTime();
            mc.player.playSound(SoundEvents.ENDERMAN_STARE, 0.55f, 0.65f);
        }
    }

    private static boolean inside() {
        var level = Minecraft.getInstance().level;
        return level != null && level == readingWorld && level.dimension() == Season.WORLD;
    }

    @SubscribeEvent
    public void atmosphere(ClientTickEvent.Post event) {
        if (!inside()) {
            readingWorld = null;
            vision = null;
            mist = 0;
            return;
        }
        mist = Mth.approach(mist, reading.fog() ? 1 : 0, 0.06f);
    }

    @SubscribeEvent
    public void renderVision(RenderLevelStageEvent event) {
        if (!inside() || vision == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double progress = Math.clamp((mc.level.getGameTime() - started + partial) / 60.0, 0, 1);
        Vec3 pos = origin.lerp(target, progress);
        Vec3 relative = pos.subtract(event.getCamera().getPosition());
        float yaw = (float) Math.toDegrees(Math.atan2(origin.x - target.x, target.z - origin.z));
        vision.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        vision.yBodyRot = vision.yBodyRotO = vision.yHeadRot = vision.yHeadRotO = yaw;
        var buffers = mc.renderBuffers().bufferSource();
        mc.getEntityRenderDispatcher().render(vision, relative.x, relative.y, relative.z, yaw, partial,
            event.getPoseStack(), buffers, LightTexture.pack(4, 4));
        buffers.endBatch();
    }

    @SubscribeEvent
    public void fog(ViewportEvent.RenderFog event) {
        if (!inside() || mist == 0 || event.getType() != FogType.NONE) return;
        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        event.setNearPlaneDistance(Mth.lerp(mist, near, Math.min(near, 1.5f)));
        event.setFarPlaneDistance(Mth.lerp(mist, far, Math.min(far, 25)));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void fogColor(ViewportEvent.ComputeFogColor event) {
        if (!inside() || mist == 0 || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        event.setRed(Mth.lerp(mist, event.getRed(), 0.16f));
        event.setGreen(Mth.lerp(mist, event.getGreen(), 0.23f));
        event.setBlue(Mth.lerp(mist, event.getBlue(), 0.27f));
    }

    @SubscribeEvent
    public void hud(RenderGuiEvent.Post event) {
        if (!inside() || Minecraft.getInstance().options.hideGui) return;
        var mc = Minecraft.getInstance();
        var graphics = event.getGuiGraphics();
        var status = Component.translatable(reading.fog() ? "fog.hud_fog" : "fog.hud_clear");
        var filter = Component.translatable(reading.charge() < 0 ? "fog.hud_bare" : "fog.mask_charge", reading.charge());
        int right = 16 + Math.max(mc.font.width(status), mc.font.width(filter));
        graphics.fill(5, 6, right, 32, 0xc5101c21);
        graphics.fill(5, 6, 7, 32, reading.fog() ? 0xffd2a468 : 0xff57c7c7);
        graphics.drawString(mc.font, status, 11, 10, 0xffe0ece7, false);
        graphics.drawString(mc.font, filter, 11, 21, reading.charge() == 0 ? 0xffe58e6c : 0xffa6c4c4, false);
    }
}
