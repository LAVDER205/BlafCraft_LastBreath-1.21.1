package net.blafteam.blafcraft_lb.client;

import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.puppet.SteamPuppet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

/** Точки поворота ног расположены на осях шарниров, голова поворачивается отдельно от котла. */
public final class PuppetModel extends HierarchicalModel<SteamPuppet> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(BlafCraft_LB.id("steam_puppet"), "main");
    private final ModelPart root, boiler, head, leftLeg, rightLeg, leftArm, rightArm, crate;

    public PuppetModel(ModelPart root) {
        this.root = root;
        boiler = root.getChild("boiler");
        head = boiler.getChild("head");
        crate = boiler.getChild("crate");
        leftArm = boiler.getChild("left_arm");
        rightArm = boiler.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("boiler", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-5, -9, -3, 10, 10, 7)
            .texOffs(2, 27).addBox(-6, -7, -3.5f, 12, 2, 8)
            .texOffs(2, 27).addBox(-5.5f, -1, -3.5f, 11, 2, 8)
            .texOffs(36, 0).addBox(-4, -14, 2, 2, 7, 2)
            .texOffs(42, 16).addBox(-1.5f, -5, -4, 3, 3, 2)
            .texOffs(33, 25).addBox(-4, -8, 4, 3, 8, 3)
            .texOffs(33, 25).addBox(1, -8, 4, 3, 8, 3), PartPose.offset(0, 14, 0));
        body.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 17).addBox(-4, -5, -3, 8, 5, 6)
            .texOffs(42, 16).addBox(-3.5f, -4, -4, 3, 3, 2)
            .texOffs(42, 16).addBox(0.5f, -4, -4, 3, 3, 2), PartPose.offset(0, -9, 0));
        body.addOrReplaceChild("crate", CubeListBuilder.create().texOffs(0, 38).addBox(-5, -6, 3, 10, 7, 4), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            String name = side > 0 ? "left" : "right";
            root.addOrReplaceChild(name + "_leg", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-1.5f, 0, -1.5f, 3, 8, 3)
                .texOffs(33, 25).addBox(-2, 3, -2, 4, 3, 4)
                .texOffs(30, 36).addBox(-2, 8, -3, 4, 2, 6), PartPose.offset(side * 3, 14, 0));
            body.addOrReplaceChild(name + "_arm", CubeListBuilder.create()
                .texOffs(33, 25).addBox(-2, -1, -2, 4, 4, 4)
                .texOffs(48, 0).addBox(-1, 2, -1, 2, 7, 2)
                .texOffs(30, 36).addBox(-1.5f, 8, -2, 3, 3, 3), PartPose.offset(side * 6, -6, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(SteamPuppet entity, float stride, float weight, float age, float yaw, float pitch) {
        float swing = Mth.cos(stride * 0.7f) * weight;
        leftLeg.xRot = swing;
        rightLeg.xRot = -swing;
        leftArm.xRot = -swing * 0.65f;
        rightArm.xRot = swing * 0.65f;
        boiler.y = 14 + Mth.sin(age * 0.22f) * 0.12f;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        crate.visible = entity.freight();
    }
}
