package my.mod.module.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.ColorOptions;
import my.mod.module.setting.EnumSetting;
import my.mod.module.setting.NumberSetting;
import my.mod.util.RenderUtil;
import net.minecraft.block.*;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * X-Ray (ESP по блокам): мир выглядит как обычно, но у видимых блоков рисуется обводка,
 * а руды подсвечиваются цветной рамкой + заливкой сквозь стены. Работает и с Sodium.
 */
public class Xray extends Module {
    /** Оставлено для BlockMixin (старый режим), всегда false. */
    public static volatile boolean active;
    public static Xray INSTANCE;

    private final BoolSetting transparent = bool("Transparent", true); // скрыть все блоки, кроме руд
    private final BoolSetting outlines = bool("BlockOutlines", true);
    private final BoolSetting fill = bool("OreFill", true);
    private final BoolSetting storage = bool("Storage", true);
    private final BoolSetting spawners = bool("Spawners", true);
    private final BoolSetting lava = bool("Lava", true);
    public enum OreColors { AUTO, CUSTOM }
    private final EnumSetting<OreColors> oreColors = mode("OreColors", OreColors.AUTO);
    private final ColorOptions oreColor = color("Ore", ColorOptions.Mode.STATIC, 0x33E6FF);
    private final ColorOptions outlineColor = color("Outline", ColorOptions.Mode.STATIC, 0x9AA0A8);
    private final NumberSetting fillAlpha = num("FillAlpha", 0.30, 0.05, 0.9, 0.05);
    private final NumberSetting outlineAlpha = num("OutlineAlpha", 0.55, 0.1, 1.0, 0.05);
    private final NumberSetting oreRadius = num("OreRadius", 24, 8, 48, 2);
    private final NumberSetting outlineRadius = num("OutlineRadius", 14, 3, 24, 1);

    private record Ore(BlockPos pos, int rgb) {}

    private volatile List<Ore> ores = new ArrayList<>();
    private volatile List<BlockPos> surface = new ArrayList<>();
    private int timer;
    private BlockPos lastScan;

    public Xray(int key) {
        super("Xray", Category.RENDER, key);
        INSTANCE = this;
    }

    private boolean lastTransparent;

    private void reload() {
        if (mc.worldRenderer != null && mc.world != null) mc.worldRenderer.reload();
    }

    @Override protected void onEnable() {
        timer = 0; lastScan = null;
        lastTransparent = transparent.get(); active = lastTransparent; reload();
    }
    @Override protected void onDisable() {
        ores = new ArrayList<>(); surface = new ArrayList<>();
        active = false; reload();
    }

    /** Вызывается миксином из потока построения чанков - только чтение. */
    public boolean isVisible(BlockState s) { return oreColor(s) != -1; }

    /** Цвет подсветки руды или -1, если блок не интересен. */
    private int oreColor(BlockState s) {
        if (s.isAir()) return -1;
        if (s.isIn(BlockTags.DIAMOND_ORES)) return 0x33E6FF;
        if (s.isIn(BlockTags.EMERALD_ORES)) return 0x22FF55;
        if (s.isIn(BlockTags.GOLD_ORES)) return 0xFFD400;
        if (s.isIn(BlockTags.IRON_ORES)) return 0xE0B08A;
        if (s.isIn(BlockTags.REDSTONE_ORES)) return 0xFF2222;
        if (s.isIn(BlockTags.LAPIS_ORES)) return 0x3355FF;
        if (s.isIn(BlockTags.COPPER_ORES)) return 0xFF8844;
        if (s.isIn(BlockTags.COAL_ORES)) return 0x888888;
        Block b = s.getBlock();
        if (b == Blocks.ANCIENT_DEBRIS) return 0xA0522D;
        if (b == Blocks.NETHER_QUARTZ_ORE) return 0xFFFFFF;
        if (b == Blocks.NETHER_GOLD_ORE) return 0xFFD400;
        if (spawners.get() && b == Blocks.SPAWNER) return 0xAA00FF;
        if (storage.get() && (b instanceof ChestBlock || b instanceof ShulkerBoxBlock || b instanceof BarrelBlock))
            return 0xFF9900;
        if (storage.get() && b == Blocks.ENDER_CHEST) return 0xCC00FF;
        if (lava.get() && b == Blocks.LAVA) return 0xFF5500;
        return -1;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;
        if (transparent.get() != lastTransparent) {
            lastTransparent = transparent.get(); active = lastTransparent; reload();
        }
        BlockPos pp = mc.player.getBlockPos();
        if (timer-- > 0 && lastScan != null && lastScan.getSquaredDistance(pp) < 9) return;
        timer = 10;
        lastScan = pp;

        int R = oreRadius.i(), r = outlineRadius.i();
        List<Ore> newOres = new ArrayList<>();
        List<BlockPos> newSurface = new ArrayList<>();
        BlockPos.Mutable m = new BlockPos.Mutable();
        BlockPos.Mutable n = new BlockPos.Mutable();

        for (int x = -R; x <= R; x++) for (int y = -R; y <= R; y++) for (int z = -R; z <= R; z++) {
            m.set(pp.getX() + x, pp.getY() + y, pp.getZ() + z);
            if (m.getY() < mc.world.getBottomY() || m.getY() >= mc.world.getTopY()) continue;
            BlockState st = mc.world.getBlockState(m);
            if (st.isAir()) continue;
            int c = oreColor(st);
            if (c != -1) {
                if (newOres.size() < 3000) newOres.add(new Ore(m.toImmutable(), c));
                continue;
            }
            if (outlines.get() && Math.abs(x) <= r && Math.abs(y) <= r && Math.abs(z) <= r
                    && newSurface.size() < 6000 && st.isOpaque()) {
                for (Direction d : Direction.values()) {
                    n.set(m, d);
                    if (!mc.world.getBlockState(n).isOpaque()) { newSurface.add(m.toImmutable()); break; }
                }
            }
        }
        ores = newOres;
        surface = newSurface;
    }

    private int orePaint(Ore ore, int i) {
        return oreColors.get() == OreColors.CUSTOM ? oreColor.get((i % 32) / 32f) : ore.rgb();
    }

    @Override
    public void onRender(MatrixStack ms, float td, Camera camera) {
        Matrix4f m = ms.peek().getPositionMatrix();
        List<Ore> o = ores;
        List<BlockPos> s = surface;

        if (fill.get() && !o.isEmpty()) {
            BufferBuilder q = RenderUtil.beginQuads();
            int k = 0;
            for (Ore ore : o) RenderUtil.fillBox(q, m, new Box(ore.pos()).expand(0.002), orePaint(ore, k++), fillAlpha.f());
            RenderUtil.endQuads(q);
            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        }

        BufferBuilder bb = RenderUtil.begin();
        if (outlines.get()) {
            int k = 0;
            for (BlockPos p : s) RenderUtil.box(bb, m, new Box(p), outlineColor.get((k++ % 64) / 64f), outlineAlpha.f());
        }
        int k2 = 0;
        for (Ore ore : o) RenderUtil.box(bb, m, new Box(ore.pos()).expand(0.002), orePaint(ore, k2++), 1f);
        RenderUtil.end(bb);
    }
}
