package com.wjys.esplink.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wjys.esplink.ESPLink;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class EspCarModel extends EntityModel<EspCarEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ESPLink.MODID, "esp_car"), "main");

    private final ModelPart body;
    private final ModelPart wheelFL;
    private final ModelPart wheelFR;
    private final ModelPart wheelRL;
    private final ModelPart wheelRR;

    public EspCarModel(ModelPart root) {
        this.body = root.getChild("body");
        this.wheelFL = root.getChild("wheel_fl");
        this.wheelFR = root.getChild("wheel_fr");
        this.wheelRL = root.getChild("wheel_rl");
        this.wheelRR = root.getChild("wheel_rr");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-8f, -4f, -14f, 16, 5, 28),
                PartPose.offset(0, 20, 0));

        root.addOrReplaceChild("wheel_fl",
                CubeListBuilder.create()
                        .texOffs(0, 34)
                        .addBox(-2f, -2f, -2f, 4, 4, 4),
                PartPose.offset(6, 22, -10));

        root.addOrReplaceChild("wheel_fr",
                CubeListBuilder.create()
                        .texOffs(0, 34)
                        .addBox(-2f, -2f, -2f, 4, 4, 4),
                PartPose.offset(-6, 22, -10));

        root.addOrReplaceChild("wheel_rl",
                CubeListBuilder.create()
                        .texOffs(0, 34)
                        .addBox(-2f, -2f, -2f, 4, 4, 4),
                PartPose.offset(6, 22, 10));

        root.addOrReplaceChild("wheel_rr",
                CubeListBuilder.create()
                        .texOffs(0, 34)
                        .addBox(-2f, -2f, -2f, 4, 4, 4),
                PartPose.offset(-6, 22, 10));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(EspCarEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float steerAngle = entity.getSteeringAngle() * 0.5f;
        wheelFL.yRot = (float) Math.toRadians(steerAngle);
        wheelFR.yRot = (float) Math.toRadians(steerAngle);

        float speed = entity.getCarSpeed() * 0.02f;
        float wheelRot = entity.tickCount * speed;
        wheelFL.xRot = wheelRot;
        wheelFR.xRot = wheelRot;
        wheelRL.xRot = wheelRot;
        wheelRR.xRot = wheelRot;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, int color) {
        body.render(poseStack, buffer, packedLight, packedOverlay, color);
        wheelFL.render(poseStack, buffer, packedLight, packedOverlay, color);
        wheelFR.render(poseStack, buffer, packedLight, packedOverlay, color);
        wheelRL.render(poseStack, buffer, packedLight, packedOverlay, color);
        wheelRR.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
