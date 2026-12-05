package com.nightwatch.stalker.client;

import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.entity.StalkerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class StalkerEyesLayer extends EyesLayer<StalkerEntity, HumanoidModel<StalkerEntity>> {
    private static final RenderType EYES =
            RenderType.eyes(new ResourceLocation(StalkerMod.MODID, "textures/entity/stalker_eyes.png"));

    public StalkerEyesLayer(RenderLayerParent<StalkerEntity, HumanoidModel<StalkerEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, StalkerEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) return;   // no floating eyes while it is retreating
        super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTick,
                ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    public RenderType renderType() {
        return EYES;
    }
}
