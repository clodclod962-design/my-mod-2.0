package my.mod.module.impl;

import my.mod.MyMod;
import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.ColorOptions;
import my.mod.module.setting.NumberSetting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class HudModule extends Module {
    private final BoolSetting watermark = bool("Watermark", true);
    private final BoolSetting fps = bool("FPS", true);
    private final BoolSetting coordinates = bool("Coordinates", true);
    private final BoolSetting direction = bool("Direction", true);
    private final BoolSetting biome = bool("Biome", true);
    private final BoolSetting speed = bool("Speed", true);
    private final BoolSetting server = bool("World/Server", true);
    private final BoolSetting gameTime = bool("GameTime", true);
    private final BoolSetting arrayList = bool("ArrayList", true);
    private final NumberSetting scale = num("Scale", 1.0, 0.7, 2.0, 0.1);
    private final NumberSetting offsetX = num("OffsetX", 4, 0, 100, 1);
    private final NumberSetting offsetY = num("OffsetY", 4, 0, 100, 1);
    private final ColorOptions hudColor = color("", ColorOptions.Mode.STATIC, 0xA95EFF);

    private Vec3d lastPos = Vec3d.ZERO;
    private long lastPosTime = System.nanoTime();
    private double metersPerSecond;

    public HudModule(int key) {
        super("HUD", Category.MISC, key);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        long now = System.nanoTime();
        double seconds = (now - lastPosTime) / 1_000_000_000d;
        if (seconds >= 0.25d) {
            Vec3d pos = mc.player.getPos();
            metersPerSecond = pos.distanceTo(lastPos) / seconds;
            lastPos = pos;
            lastPosTime = now;
        }
    }

    public void render(DrawContext context) {
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        TextRenderer renderer = mc.textRenderer;
        int accent = 0xFF000000 | hudColor.get(0f);
        int x = offsetX.i();
        int y = offsetY.i();

        if (watermark.get()) {
            context.drawText(renderer, "MYMOD 2.0", x, y, 0xFF000000 | accent, true);
        }

        List<String> lines = new ArrayList<>(8);
        if (fps.get()) lines.add("FPS " + mc.getCurrentFps());
        if (coordinates.get()) lines.add(String.format(Locale.ROOT, "XYZ %.1f / %.1f / %.1f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (direction.get()) lines.add("Facing " + facing(mc.player.getYaw()));
        if (biome.get()) lines.add("Biome " + biomeName());
        if (speed.get()) lines.add(String.format(Locale.ROOT, "Speed %.2f m/s", metersPerSecond));
        if (server.get()) lines.add("World " + worldName());
        if (gameTime.get()) lines.add("Time " + mcWorldTime());

        int lineY = y + (watermark.get() ? 12 : 0);
        for (String line : lines) {
            context.fill(x - 2, lineY - 1, x + renderer.getWidth(line) + 4, lineY + 9, 0xA0101016);
            context.fill(x - 2, lineY - 1, x, lineY + 9, 0xFF000000 | accent);
            context.drawText(renderer, line, x + 2, lineY, 0xFFF2F2F7, true);
            lineY += (int) (10 * scale.get());
        }

        if (arrayList.get()) drawArrayList(context, renderer, accent);
    }

    private void drawArrayList(DrawContext context, TextRenderer renderer, int accent) {
        if (MyMod.MODULES == null) return;
        List<Module> enabled = new ArrayList<>();
        for (Module module : MyMod.MODULES.getAll()) {
            if (module.isEnabled() && module != this) enabled.add(module);
        }
        enabled.sort(Comparator.comparingInt((Module module) -> renderer.getWidth(module.getName())).reversed());

        int screenWidth = mc.getWindow().getScaledWidth();
        int y = offsetY.i();
        for (int i = 0; i < enabled.size(); i++) {
            String name = enabled.get(i).getName();
            int width = renderer.getWidth(name);
            int x = screenWidth - width - offsetX.i();
            int color = 0xFF000000 | hudColor.get(i * 0.05f);
            context.fill(x - 4, y - 1, screenWidth - offsetX.i() + 2, y + 9, 0x98101016);
            context.fill(screenWidth - offsetX.i() + 2, y - 1, screenWidth - offsetX.i() + 4, y + 9, color);
            context.drawText(renderer, name, x, y, 0xFFFFFFFF, true);
            y += (int) (11 * scale.get());
        }
    }

    private static String facing(float yaw) {
        float normalized = ((yaw % 360f) + 360f) % 360f;
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        int index = Math.round(normalized / 45f) & 7;
        return names[index];
    }

    private String biomeName() {
        if (mc.world == null || mc.player == null) return "Unknown";
        var entry = mc.world.getBiome(mc.player.getBlockPos());
        var key = entry.getKey();
        if (key.isPresent()) return key.get().getValue().getPath();
        return "Unknown";
    }

    private String worldName() {
        if (mc.isInSingleplayer() && mc.getServer() != null) {
            return mc.getServer().getSaveProperties().getLevelName();
        }
        if (mc.getNetworkHandler() != null && mc.getNetworkHandler().getServerInfo() != null) {
            return mc.getNetworkHandler().getServerInfo().address;
        }
        return "Singleplayer";
    }

    private String mcWorldTime() {
        if (mc.world == null) return "0:00";
        long time = mc.world.getTimeOfDay() % 24000L;
        long ticks = time >= 0 ? time : time + 24000L;
        long hours = (ticks / 1000L + 6L) % 24L;
        long minutes = (ticks % 1000L) * 60L / 1000L;
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
    }
}
