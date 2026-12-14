package my.mod.mixin;

import my.mod.module.impl.WeaponFx;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Размер и смещение оружия в руке (WeaponFx). push на входе, pop на выходе. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void mymod$pre(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                           float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                           VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        WeaponFx fx = WeaponFx.INSTANCE;
        if (fx == null || !fx.wantsTransform(item)) return;
        matrices.push();
        matrices.translate(fx.x(), fx.y(), fx.z());
        float s = fx.scaleValue();
        matrices.scale(s, s, s);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void mymod$post(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                            VertexConsumerProvider vcp, int light, CallbackInfo ci) {
        WeaponFx fx = WeaponFx.INSTANCE;
        if (fx == null || !fx.wantsTransform(item)) return;
        matrices.pop();
    }
}
