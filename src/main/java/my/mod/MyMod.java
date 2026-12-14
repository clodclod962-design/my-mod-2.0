package my.mod;

import my.mod.config.Config;
import my.mod.gui.ClickGui;
import my.mod.module.ModuleManager;
import my.mod.module.impl.HudModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import my.mod.module.impl.HitEffects;
import net.minecraft.util.ActionResult;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MyMod implements ClientModInitializer {
    /** Горячая клавиша меню. */
    public static final int GUI_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;
    private static KeyBinding guiKeyBinding;

    public static ModuleManager MODULES;

    @Override
    public void onInitializeClient() {
        guiKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.mymod.gui",
                InputUtil.Type.KEYSYM,
                GUI_KEY,
                "category.mymod"
        ));

        // Модули создаём, когда клиент уже полностью запущен (MinecraftClient точно существует).
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            try {
                ModuleManager mm = new ModuleManager();
                mm.init();
                MODULES = mm;
                Config.load();
            } catch (Throwable t) {
                System.err.println("[MyMod] init failed: " + t);
                t.printStackTrace();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (guiKeyBinding.wasPressed()
                    && client.player != null
                    && client.world != null
                    && !(client.currentScreen instanceof ClickGui)) {
                client.setScreen(new ClickGui(client.currentScreen));
            }

            if (MODULES == null) return;
            try { MODULES.onTick(); } catch (Throwable t) { t.printStackTrace(); }
        });

        HudRenderCallback.EVENT.register((ctx, tickDelta) -> {
            if (MODULES == null) return;
            HudModule hud = MODULES.get(HudModule.class);
            if (hud != null && hud.isEnabled()) hud.render(ctx);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && MODULES != null) {
                HitEffects fx = MODULES.get(HitEffects.class);
                if (fx != null && fx.isEnabled()) fx.onHit(entity);
            }
            return ActionResult.PASS;
        });

        WorldRenderEvents.LAST.register(ctx -> {
            if (MODULES == null) return;
            MODULES.onRender(ctx.matrixStack(), ctx.tickDelta(), ctx.camera());
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
    }
}
