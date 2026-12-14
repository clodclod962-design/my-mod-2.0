package my.mod.module.impl;

import my.mod.module.Category;
import my.mod.module.Module;
import my.mod.module.setting.BoolSetting;
import my.mod.module.setting.NumberSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * Сам ест, как только голод опустился до порога: берёт еду из левой руки или хотбара,
 * начинает есть в тот же тик и дожёвывает до конца, потом возвращает прежний слот.
 */
public class AutoEat extends Module {
    private final NumberSetting hunger = num("Hunger", 18, 1, 19, 1);
    private final BoolSetting allowBad = bool("AllowBadFood", false);
    private final BoolSetting pauseOnScreen = bool("PauseInGui", true);

    private boolean eating;
    private Hand hand = Hand.MAIN_HAND;
    private int prevSlot = -1;
    private int guard; // тики до принудительного завершения (защита от зависания)

    public AutoEat(int key) { super("AutoEat", Category.PLAYER, key); }

    @Override protected void onDisable() { stop(); }

    private boolean hungry(ClientPlayerEntity p) {
        return p.getHungerManager().getFoodLevel() <= hunger.i() && p.getHungerManager().isNotFull();
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;

        if (pauseOnScreen.get() && mc.currentScreen != null) { if (eating) stop(); return; }

        if (eating) {
            ItemStack held = p.getStackInHand(hand);
            if (!hungry(p) || !isGood(held) || guard-- <= 0) { stop(); return; }
            // удерживаем использование: если игра по какой-то причине его сбросила - начинаем заново
            if (!p.isUsingItem()) mc.interactionManager.interactItem(p, hand);
            mc.options.useKey.setPressed(true);
            return;
        }

        if (!hungry(p) || p.isUsingItem()) return;

        if (isGood(p.getOffHandStack())) {
            hand = Hand.OFF_HAND;
        } else {
            int slot = findFood(p);
            if (slot < 0) return;
            prevSlot = p.getInventory().selectedSlot;
            p.getInventory().selectedSlot = slot;
            hand = Hand.MAIN_HAND;
        }
        eating = true;
        guard = 80;
        mc.interactionManager.interactItem(p, hand); // начинаем есть сразу, в этом же тике
        mc.options.useKey.setPressed(true);
    }

    private void stop() {
        if (!eating && prevSlot < 0) return;
        mc.options.useKey.setPressed(false);
        if (mc.player != null && prevSlot >= 0) mc.player.getInventory().selectedSlot = prevSlot;
        prevSlot = -1;
        eating = false;
    }

    private int findFood(ClientPlayerEntity p) {
        int best = -1, bestFood = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!isGood(s)) continue;
            int f = s.getItem().getFoodComponent().getHunger();
            if (f > bestFood) { bestFood = f; best = i; }
        }
        return best;
    }

    private boolean isGood(ItemStack s) {
        if (s.isEmpty() || !s.getItem().isFood() || s.isOf(Items.CHORUS_FRUIT)) return false;
        FoodComponent fc = s.getItem().getFoodComponent();
        if (fc == null) return false;
        if (allowBad.get()) return true;
        for (var e : fc.getStatusEffects()) {
            if (e.getFirst().getEffectType().getCategory() == StatusEffectCategory.HARMFUL) return false;
        }
        return true;
    }
}
