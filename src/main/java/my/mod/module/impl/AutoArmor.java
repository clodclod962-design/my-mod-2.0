package my.mod.module.impl;

import my.mod.module.Category;
import my.mod.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/** Надевает лучшую броню из инвентаря (защита + прочность брони + чары), заменяя худшую. */
public class AutoArmor extends Module {
    private int cooldown;

    public AutoArmor(int key) { super("AutoArmor", Category.PLAYER, key); }

    private static int armorSlot(EquipmentSlot s) {
        return switch (s) { case HEAD -> 5; case CHEST -> 6; case LEGS -> 7; default -> 8; };
    }

    private static double score(ItemStack st) {
        if (!(st.getItem() instanceof ArmorItem a)) return -1;
        double s = a.getProtection() * 10.0 + a.getToughness() * 3.0
                + EnchantmentHelper.getLevel(Enchantments.PROTECTION, st) * 2.0
                + EnchantmentHelper.getLevel(Enchantments.BLAST_PROTECTION, st) * 1.0
                + EnchantmentHelper.getLevel(Enchantments.PROJECTILE_PROTECTION, st) * 0.5
                + EnchantmentHelper.getLevel(Enchantments.UNBREAKING, st) * 0.3;
        if (st.isDamageable()) s += 0.5 * (1.0 - (double) st.getDamage() / st.getMaxDamage());
        return s;
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) return;
        if (p.currentScreenHandler != p.playerScreenHandler) return;
        if (cooldown-- > 0) return;
        if (!p.playerScreenHandler.getCursorStack().isEmpty()) return;

        int syncId = p.playerScreenHandler.syncId;
        for (EquipmentSlot es : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int aSlot = armorSlot(es);
            ItemStack worn = p.playerScreenHandler.getSlot(aSlot).getStack();
            if (!worn.isEmpty() && EnchantmentHelper.hasBindingCurse(worn)) continue;
            double best = worn.isEmpty() ? -1 : score(worn);
            int bestSlot = -1;
            for (int slot = 9; slot <= 44; slot++) {
                ItemStack st = p.playerScreenHandler.getSlot(slot).getStack();
                if (!(st.getItem() instanceof ArmorItem a) || a.getSlotType() != es) continue;
                double sc = score(st);
                if (sc > best + 0.01) { best = sc; bestSlot = slot; }
            }
            if (bestSlot == -1) continue;

            if (worn.isEmpty()) {
                mc.interactionManager.clickSlot(syncId, bestSlot, 0, SlotActionType.QUICK_MOVE, p);
            } else {
                // подняли новую -> поставили в слот брони (старая оказывается на курсоре) -> вернули старую на место
                mc.interactionManager.clickSlot(syncId, bestSlot, 0, SlotActionType.PICKUP, p);
                mc.interactionManager.clickSlot(syncId, aSlot, 0, SlotActionType.PICKUP, p);
                mc.interactionManager.clickSlot(syncId, bestSlot, 0, SlotActionType.PICKUP, p);
            }
            cooldown = 4;
            return;
        }
    }
}
