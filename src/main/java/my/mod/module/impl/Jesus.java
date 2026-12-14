package my.mod.module.impl;

import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;

/** Ходьба по воде и лаве. Твёрдая поверхность - в FluidBlockMixin; Shift - погрузиться. */
public class Jesus extends Module {
    public static Jesus INSTANCE;

    private final BoolSetting water = bool("Water", true);
    private final BoolSetting lava = bool("Lava", true);
    private final NumberSetting rise = num("RiseSpeed", 0.15, 0.05, 0.5, 0.01);

    public Jesus(int key) { super("Jesus", Category.MOVEMENT, key); INSTANCE = this; }

    public boolean allows(boolean isLava) { return isLava ? lava.get() : water.get(); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || p.isSneaking() || p.getAbilities().flying) return;
        boolean inWater = water.get() && p.isTouchingWater();
        boolean inLava = lava.get() && p.isInLava();
        if (inWater || inLava) {
            // всплываем, пока не встанем на поверхность
            p.setVelocity(p.getVelocity().x, Math.max(p.getVelocity().y, rise.get()), p.getVelocity().z);
        }
    }
}
