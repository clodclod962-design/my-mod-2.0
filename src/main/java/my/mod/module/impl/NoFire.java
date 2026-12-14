package my.mod.module.impl;

import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;

/** Убирает огонь на экране (оверлей горения) и анимацию огня на модели игрока. Логика - в миксинах. */
public class NoFire extends Module {
    public static NoFire INSTANCE;
    private final BoolSetting overlay = bool("ScreenOverlay", true);
    private final BoolSetting model = bool("OwnModelFire", true);

    public NoFire(int key) { super("NoFire", Category.RENDER, key); INSTANCE = this; }

    public static boolean hideOverlay() { return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.overlay.get(); }
    public static boolean hideModelFire() { return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.model.get(); }
}
