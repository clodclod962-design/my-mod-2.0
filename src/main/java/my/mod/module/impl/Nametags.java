package my.mod.module.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.ColorOptions;
import my.mod.module.setting.NumberSetting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** Крупные неймтеги над игроками, видимые сквозь стены: ник, HP, предмет в руке. */
public class Nametags extends Module {
    private final NumberSetting range = num("Range", 128, 16, 256, 8);
    private final NumberSetting scale = num("Scale", 1.0, 0.5, 3.0, 0.1);
    private final BoolSetting health = bool("Health", true);
    private final BoolSetting hand = bool("HeldItem", true);
    private final ColorOptions nameColor = color("Name", ColorOptions.Mode.STATIC, 0xFFFFFF);
    private final BoolSetting self = bool("Self", false);

    public Nametags(int key) { super("Nametags", Category.RENDER, key); }

    @Override
    public void onRender(MatrixStack ms, float td, Camera camera) {
        TextRenderer tr = mc.textRenderer;
        VertexConsumerProvider.Immediate vc = mc.getBufferBuilders().getEntityVertexConsumers();

        for (PlayerEntity e : mc.world.getPlayers()) {
            if (e == mc.player && !self.get()) continue;
            double dist = e.distanceTo(mc.player);
            if (dist > range.get() || !e.isAlive()) continue;

            double x = MathHelper.lerp(td, e.prevX, e.getX());
            double y = MathHelper.lerp(td, e.prevY, e.getY());
            double z = MathHelper.lerp(td, e.prevZ, e.getZ());

            ms.push();
            ms.translate(x, y + e.getHeight() + 0.45, z);
            ms.multiply(camera.getRotation());
            float s = 0.022f * scale.f() * (float) Math.max(1.0, dist / 7.0);
            ms.scale(-s, -s, s);
            Matrix4f mat = ms.peek().getPositionMatrix();

            float hp = e.getHealth() + e.getAbsorptionAmount();
            float f = MathHelper.clamp(e.getHealth() / e.getMaxHealth(), 0f, 1f);
            int hpCol = 0xFF000000 | ((int) (255 * (1f - f)) << 16) | ((int) (255 * f) << 8) | 0x20;

            String name = e.getName().getString();
            String hpText = health.get() ? String.format(" %.1f", hp) : "";
            float w = tr.getWidth(name + hpText);
            float cx = -w / 2f;
            tr.draw(name, cx, 0, 0xFF000000 | nameColor.get(0f), false, mat, vc, TextRenderer.TextLayerType.SEE_THROUGH, 0x90000000, 0xF000F0);
            if (health.get())
                tr.draw(hpText, cx + tr.getWidth(name), 0, hpCol, false, mat, vc, TextRenderer.TextLayerType.SEE_THROUGH, 0x90000000, 0xF000F0);

            if (hand.get()) {
                ItemStack st = e.getMainHandStack();
                if (!st.isEmpty()) {
                    String it = st.getName().getString();
                    tr.draw(it, -tr.getWidth(it) / 2f, 10, 0xFFAAAAAA, false, mat, vc,
                            TextRenderer.TextLayerType.SEE_THROUGH, 0x60000000, 0xF000F0);
                }
            }
            vc.draw();
            ms.pop();
        }
        // вернуть состояние для следующих модулей
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
    }
}
