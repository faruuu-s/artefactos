package com.george.artefactos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Muestra los amuletos colgados en el pecho. */
public class AmuletoRender implements TrinketRenderer {
    public static void registrar() {
        AmuletoRender dibujo = new AmuletoRender();
        Amuleto.ITEMS.forEach(item -> TrinketRendererRegistry.registerRenderer(item, dibujo));
    }

    @Override
    public void render(ItemStack stack, SlotReference slot, EntityModel<? extends LivingEntity> modelo,
                       PoseStack matrices, MultiBufferSource buffers, int luz, LivingEntity entidad,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress,
                       float headYaw, float headPitch) {
        if (!(modelo instanceof HumanoidModel<?> humano)) return;
        boolean conPechera = !entidad.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        // Ranura 0 al centro, 1 a un lado, 2 al otro
        float lado = slot.index() == 1 ? -0.16f : slot.index() == 2 ? 0.16f : 0f;

        matrices.pushPose();
        humano.body.translateAndRotate(matrices);
        matrices.translate(lado, 0.23, conPechera ? -0.30 : -0.16);
        matrices.mulPose(Axis.XP.rotationDegrees(180));
        matrices.scale(0.42f, 0.42f, 0.42f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, luz,
                OverlayTexture.NO_OVERLAY, matrices, buffers, entidad.level(), 0);
        matrices.popPose();
    }
}
