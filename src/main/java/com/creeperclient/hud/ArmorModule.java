package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class ArmorModule extends HudModule {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Setting.Choice mode = add(new Setting.Choice("mode", "Durability", 0, "Number", "Percent", "Hidden"));

    public ArmorModule() {
        super("armor", "Armor Status", "Armadura equipada con su icono y durabilidad.", false, false, 0.01f, 0.65f);
    }

    @Override
    protected int contentWidth(Minecraft mc, boolean editing) {
        int text = mode.get() == 2 ? 0 : mc.font.width("0000/0000") + 3;
        return 16 + text;
    }

    @Override
    protected int contentHeight(Minecraft mc, boolean editing) {
        return 18 * SLOTS.length - 2;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Minecraft mc, boolean editing) {
        for (int i = 0; i < SLOTS.length; i++) {
            int y = i * 18;
            ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty()) {
                if (editing) {
                    g.outline(0, y, 16, 16, 0x50FFFFFF);
                }
                continue;
            }
            g.item(stack, 0, y);
            if (mode.get() != 2 && stack.isDamageableItem()) {
                int max = stack.getMaxDamage();
                int left = max - stack.getDamageValue();
                String text = mode.get() == 0 ? left + "/" + max : Math.round(left * 100f / max) + "%";
                g.text(mc.font, text, 19, y + 4, durabilityColor(left / (float) max), shadow.get());
            }
        }
    }

    private static int durabilityColor(float fraction) {
        if (fraction > 0.6f) {
            return 0xFF55FF55;
        }
        if (fraction > 0.3f) {
            return 0xFFFFFF55;
        }
        return 0xFFFF5555;
    }
}
