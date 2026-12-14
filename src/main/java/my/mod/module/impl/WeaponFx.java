package my.mod.module.impl;

import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.EnumSetting;
import my.mod.module.setting.NumberSetting;
import my.mod.util.Fx;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.Vec3d;

/**
 * Эффекты оружия: частицы-аура вдоль клинка, яркий след при взмахе, кольцо частиц вокруг игрока
 * и изменение размера/положения оружия в руке (через HeldItemRendererMixin).
 */
public class WeaponFx extends Module {
    public static WeaponFx INSTANCE;

    private final EnumSetting<Fx> aura = mode("AuraParticle", Fx.END_ROD);
    private final EnumSetting<Fx> trail = mode("TrailParticle", Fx.FLAME);
    private final BoolSetting auraOn = bool("Aura", true);
    private final BoolSetting trailOn = bool("SwingTrail", true);
    private final BoolSetting orbit = bool("OrbitRing", false);
    private final NumberSetting density = num("Density", 3, 1, 12, 1);
    private final NumberSetting bladeLen = num("BladeLength", 1.6, 0.6, 3.0, 0.1);
    // положение/размер в руке (от первого лица)
    private final BoolSetting hold = bool("HoldTransform", true);
    private final NumberSetting scale = num("HeldScale", 1.25, 0.5, 2.5, 0.05);
    private final NumberSetting offX = num("HeldX", 0.0, -1.0, 1.0, 0.05);
    private final NumberSetting offY = num("HeldY", 0.0, -1.0, 1.0, 0.05);
    private final NumberSetting offZ = num("HeldZ", 0.0, -1.0, 1.0, 0.05);

    private float spin;

    public WeaponFx(int key) {
        super("WeaponFx", Category.EFFECTS, key);
        INSTANCE = this;
    }

    public static boolean isWeapon(ItemStack s) {
        return s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem || s.getItem() instanceof TridentItem;
    }

    /** Нужно ли менять положение предмета в руке (вызывается из миксина). */
    public boolean wantsTransform(ItemStack s) { return isEnabled() && hold.get() && isWeapon(s); }
    public float scaleValue() { return scale.f(); }
    public float x() { return offX.f(); }
    public float y() { return offY.f(); }
    public float z() { return offZ.f(); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        spin += 0.45f;

        if (orbit.get()) {
            for (int i = 0; i < 3; i++) {
                double a = spin + i * Math.PI * 2 / 3;
                aura.get().spawn(p.getX() + Math.cos(a) * 0.9, p.getY() + 1.0 + Math.sin(spin * 0.5 + i) * 0.5,
                        p.getZ() + Math.sin(a) * 0.9, 0, 0.01, 0);
            }
        }

        ItemStack held = p.getMainHandStack();
        if (!isWeapon(held)) return;

        Vec3d look = p.getRotationVec(1f).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d base = p.getEyePos().add(look.multiply(0.7)).add(right.multiply(0.45)).add(0, -0.35, 0);
        Vec3d up = right.crossProduct(look).normalize();
        double len = bladeLen.get();

        if (auraOn.get()) {
            for (int i = 0; i < density.i(); i++) {
                double t = Fx.rnd01() * len;
                double a = spin * 2 + t * 6;
                Vec3d c = base.add(look.multiply(t)).add(up.multiply(Math.sin(a) * 0.12)).add(right.multiply(Math.cos(a) * 0.12));
                aura.get().spawn(c.x, c.y, c.z, Fx.rnd(0.01), 0.01, Fx.rnd(0.01));
            }
        }

        if (trailOn.get() && p.handSwinging) {
            for (int i = 0; i < density.i() * 3; i++) {
                double t = Fx.rnd01() * len;
                Vec3d c = base.add(look.multiply(t)).add(right.multiply(Fx.rnd(0.35))).add(up.multiply(Fx.rnd(0.35)));
                trail.get().spawn(c.x, c.y, c.z, Fx.rnd(0.03), Fx.rnd(0.03), Fx.rnd(0.03));
            }
        }
    }
}
