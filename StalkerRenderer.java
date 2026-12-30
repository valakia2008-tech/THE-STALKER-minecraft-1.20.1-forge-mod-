package nl.horror.stalker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import nl.horror.stalker.StalkerEntity;
import nl.horror.stalker.StalkerMod;

public class StalkerRenderer extends HumanoidMobRenderer<StalkerEntity, HumanoidModel<StalkerEntity>> {
    private static final ResourceLocation SHADOW = tex("shadow");
    private static final ResourceLocation PHOTO = tex("chaser");
    private static final RenderType EYES = RenderType.eyes(tex("eyes"));

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(StalkerMod.ID, "textures/entity/" + name + ".png");
    }

    public StalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new EyesLayer<StalkerEntity, HumanoidModel<StalkerEntity>>(this) {
            @Override public RenderType renderType() { return EYES; }
        });
    }

    @Override
    public void render(StalkerEntity e, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        if (!e.isChasing()) {
            super.render(e, yaw, partial, pose, buffer, light);
            return;
        }
        pose.pushPose();
        pose.translate(0, 1.25, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180F));
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(PHOTO));
        PoseStack.Pose p = pose.last();
        vertex(vc, p, -1.25F, -1.25F, 0, 1);
        vertex(vc, p, 1.25F, -1.25F, 1, 1);
        vertex(vc, p, 1.25F, 1.25F, 1, 0);
        vertex(vc, p, -1.25F, 1.25F, 0, 0);
        pose.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float u, float v) {
        vc.vertex(p.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(p.normal(), 0, 1, 0).endVertex();
    }

    @Override public ResourceLocation getTextureLocation(StalkerEntity e) { return SHADOW; }
}
