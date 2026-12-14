package my.mod.mixin;

import my.mod.module.impl.NoFire;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
    private void mymod$noFire(MatrixStack matrices, VertexConsumerProvider vcp, Entity entity, CallbackInfo ci) {
        if (entity == MinecraftClient.getInstance().player && NoFire.hideModelFire()) ci.cancel();
    }
}
