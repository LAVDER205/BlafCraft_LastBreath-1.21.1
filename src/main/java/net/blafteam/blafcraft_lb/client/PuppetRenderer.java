package net.blafteam.blafcraft_lb.client;

import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.puppet.SteamPuppet;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public final class PuppetRenderer extends MobRenderer<SteamPuppet, PuppetModel> {
    private static final ResourceLocation SURVEY = BlafCraft_LB.id("textures/entity/survey_puppet.png");
    private static final ResourceLocation INDUCTION = BlafCraft_LB.id("textures/entity/induction_puppet.png");

    public PuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PuppetModel(context.bakeLayer(PuppetModel.LAYER)), 0.45f);
        // На отдельной развёртке оставлены лишь блики линз: их видно даже в густом тумане.
        addLayer(new EyesLayer<>(this) {
            private final RenderType lenses = RenderType.eyes(BlafCraft_LB.id("textures/entity/lens_glow.png"));
            @Override public RenderType renderType() { return lenses; }
        });
    }

    @Override public ResourceLocation getTextureLocation(SteamPuppet entity) {
        return entity.induction() ? INDUCTION : SURVEY;
    }
}
