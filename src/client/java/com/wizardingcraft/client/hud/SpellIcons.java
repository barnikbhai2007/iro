package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Little pictures that the wheel and the corner display share. */
final class SpellIcons {
    static final int SIZE = 16;
    static final int SIGN_SIZE = 9;

    static final Identifier MANA = sign("mana");
    static final Identifier COOLDOWN = sign("cooldown");
    static final Identifier LOCK = sign("lock");
    static final Identifier FAVORITE = sign("favorite");
    static final Identifier FORBIDDEN = sign("forbidden");

    private SpellIcons() {
    }

    static void draw(DrawContext context, SpellDefinition spell, int x, int y) {
        context.drawGuiTexture(WizardingCraft.id("sigil/" + spell.id().getPath()), x, y, SIZE, SIZE);
    }

    static void drawSign(DrawContext context, Identifier sign, int x, int y) {
        context.drawGuiTexture(sign, x, y, SIGN_SIZE, SIGN_SIZE);
    }

    /**
     * Darkens the part of an icon that has not recovered yet. The shadow turns away clockwise, one whole
     * pixel at a time.
     *
     * @param left share of the cooldown that is left, 0 to 1
     */
    static void shade(DrawContext context, int x, int y, float left, int argb) {
        if (left <= 0.0F) {
            return;
        }
        double recovered = (1.0 - left) * Math.PI * 2.0;
        double middle = SIZE / 2.0;
        for (int row = 0; row < SIZE; row++) {
            int start = -1;
            for (int column = 0; column <= SIZE; column++) {
                boolean dark = column < SIZE && clockAngle(column + 0.5 - middle, row + 0.5 - middle) >= recovered;
                if (dark && start < 0) {
                    start = column;
                } else if (!dark && start >= 0) {
                    context.fill(x + start, y + row, x + column, y + row + 1, argb);
                    start = -1;
                }
            }
        }
    }

    /** Clockwise from the top, 0 to a full turn. */
    private static double clockAngle(double x, double y) {
        double angle = Math.atan2(x, -y);
        return angle < 0.0 ? angle + Math.PI * 2.0 : angle;
    }

    private static Identifier sign(String name) {
        return WizardingCraft.id("sign/" + name);
    }
}
