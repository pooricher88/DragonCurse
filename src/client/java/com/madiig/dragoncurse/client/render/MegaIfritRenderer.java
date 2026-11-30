package com.madiig.dragoncurse.client.render;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.entity.MegaIfrit;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.BlazeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class MegaIfritRenderer extends MobRenderer<MegaIfrit, BlazeModel<MegaIfrit>> {
    private static final ResourceLocation FIRE = DragonCurse.id("textures/entity/mega_ifrit.png");
    private static final ResourceLocation SOUL = DragonCurse.id("textures/entity/mega_ifrit_soul.png");

    public MegaIfritRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BlazeModel<>(ctx.bakeLayer(ModelLayers.BLAZE)), 1.2f);
    }

    @Override
    public ResourceLocation getTextureLocation(MegaIfrit entity) {
        return entity.getPhase() == 2 ? SOUL : FIRE;
    }

    @Override
    protected void scale(MegaIfrit entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(2.0f, 2.0f, 2.0f);
    }

    @Override
    protected int getBlockLightLevel(MegaIfrit entity, BlockPos pos) {
        return 15;
    }
}
