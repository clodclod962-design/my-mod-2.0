package my.mod.module;

import my.mod.module.impl.*;
import my.mod.util.RenderUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ModuleManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("mymod");
    private final List<Module> modules = new ArrayList<>();

    public void init() {
        // Combat
        registerSafely("AutoTotem", () -> new AutoTotem(GLFW.GLFW_KEY_Z));
        registerSafely("AutoPearl", () -> new AutoPearl(GLFW.GLFW_KEY_X));
        // Movement
        registerSafely("Sprint", () -> new Sprint(0));
        registerSafely("Flight", () -> new Flight(GLFW.GLFW_KEY_G));
        registerSafely("Speed", () -> new Speed(0));
        registerSafely("NoFall", () -> new NoFall(0));
        registerSafely("Spider", () -> new Spider(0));
        registerSafely("AutoWalk", () -> new AutoWalk(0));
        registerSafely("AutoJump", () -> new AutoJump(0));
        registerSafely("AirJump", () -> new AirJump(0));
        registerSafely("Step", () -> new Step(0));
        registerSafely("Sneak", () -> new Sneak(0));
        registerSafely("Glide", () -> new Glide(0));
        registerSafely("Jesus", () -> new Jesus(GLFW.GLFW_KEY_L));
        // Player
        registerSafely("FastPlace", () -> new FastPlace(0));
        registerSafely("AutoRespawn", () -> new AutoRespawn(0));
        registerSafely("NoHunger", () -> new NoHunger(0));
        registerSafely("AutoEat", () -> new AutoEat(0));
        registerSafely("AutoArmor", () -> new AutoArmor(0));
        registerSafely("AutoLog", () -> new AutoLog(0));
        registerSafely("AutoHeal", () -> new AutoHeal(0));
        // Render
        registerSafely("Fullbright", () -> new Fullbright(GLFW.GLFW_KEY_B));
        registerSafely("ESP", () -> new Esp(GLFW.GLFW_KEY_N));
        registerSafely("StorageESP", () -> new StorageEsp(GLFW.GLFW_KEY_J));
        registerSafely("Tracers", () -> new Tracers(0));
        registerSafely("Nametags", () -> new Nametags(0));
        registerSafely("NoFire", () -> new NoFire(0));
        registerSafely("Xray", () -> new Xray(GLFW.GLFW_KEY_H));
        registerSafely("BlockOutline", () -> new BlockOutline(0));
        registerSafely("FovChanger", () -> new FovChanger(0));
        // Effects
        registerSafely("ChinaHat", () -> new ChinaHat(GLFW.GLFW_KEY_K));
        registerSafely("Particles", () -> new Particles(0));
        registerSafely("HitEffects", () -> new HitEffects(0));
        registerSafely("WeaponFx", () -> new WeaponFx(0));
        registerSafely("Ambience", () -> new Ambience(0));
        // Misc
        registerSafely("AntiAFK", () -> new AntiAfk(0));
        registerSafely("CommandBinds", () -> new CommandBinds(0));
        registerSafely("AutoLogin", () -> new AutoLogin(0));
        registerSafely("HUD", () -> new HudModule(0));
        HudModule hud = get(HudModule.class);
        if (hud != null) {
            try {
                hud.setEnabled(true);
            } catch (RuntimeException exception) {
                LOGGER.error("Could not enable HUD module", exception);
            }
        }
    }

    public void register(Module m) { modules.add(m); }

    private void registerSafely(String name, Supplier<? extends Module> factory) {
        try {
            register(factory.get());
        } catch (RuntimeException exception) {
            LOGGER.error("Could not initialize module {}", name, exception);
        }
    }

    public List<Module> getAll() { return modules; }

    public List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.getCategory() == c) out.add(m);
        return out;
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> clazz) {
        for (Module m : modules) if (m.getClass() == clazz) return (T) m;
        return null;
    }

    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        long window = mc.getWindow().getHandle();
        for (Module m : modules) {
            boolean down = mc.currentScreen == null && m.getKey() > 0
                    && InputUtil.isKeyPressed(window, m.getKey());
            if (down && !m.keyWasDown) m.toggle();
            m.keyWasDown = down;

            if (m.isEnabled()) m.onTick();
        }
    }

    public void onRender(MatrixStack ms, float tickDelta, Camera camera) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        boolean any = false;
        for (Module m : modules) if (m.isEnabled()) { any = true; break; }
        if (!any) return;

        Vec3d c = camera.getPos();
        RenderUtil.setup();
        ms.push();
        ms.translate(-c.x, -c.y, -c.z);
        for (Module m : modules) {
            if (m.isEnabled()) m.onRender(ms, tickDelta, camera);
        }
        ms.pop();
        RenderUtil.restore();
    }
}
