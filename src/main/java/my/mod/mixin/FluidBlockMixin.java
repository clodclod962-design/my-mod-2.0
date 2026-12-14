package my.mod.mixin;

import my.mod.module.impl.Jesus;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FluidBlock.class)
public abstract class FluidBlockMixin {
    private static final VoxelShape MYMOD_TOP = VoxelShapes.cuboid(0, 0, 0, 1, 0.9, 1);

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void mymod$jesus(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx,
                             CallbackInfoReturnable<VoxelShape> cir) {
        Jesus j = Jesus.INSTANCE;
        if (j == null || !j.isEnabled()) return;
        if (state.get(FluidBlock.LEVEL) != 0) return; // только источник
        if (!j.allows(state.getFluidState().isIn(FluidTags.LAVA))) return;
        if (!world.getFluidState(pos.up()).isEmpty()) return; // только верхний слой
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || p.isSneaking() || p.getY() < pos.getY() + 0.85) return;
        cir.setReturnValue(MYMOD_TOP);
    }
}
