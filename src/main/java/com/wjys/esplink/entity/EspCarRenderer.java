package com.wjys.esplink.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wjys.esplink.ESPLink;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class EspCarRenderer extends EntityRenderer<EspCarEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ESPLink.MODID, "textures/entity/esp_car.png");

    private final EspCarModel model;

    public EspCarRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new EspCarModel(context.bakeLayer(EspCarModel.LAYER));
        this.shadowRadius = 0.5f;
    }

    @Override
    public ResourceLocation getTextureLocation(EspCarEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(EspCarEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(0.8f, 0.8f, 0.8f);
        poseStack.translate(0, -0.5, 0);

        model.setupAnim(entity, 0, 0, entity.tickCount + partialTick, 0, 0);
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
