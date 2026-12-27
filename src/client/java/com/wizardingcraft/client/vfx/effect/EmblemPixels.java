package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.house.House;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * One dot of a House's animal, for drawing it in lights.
 *
 * @param right from the middle to the right, and {@code up} from the middle upwards: -1 to 1
 */
record EmblemPixels(double right, double up, int rgb) {
    /** Darker than this cannot be drawn with light. */
    private static final float DARK = 0.42F;

    /** Reads the picture of a House's animal. Empty if a resource pack has broken it. */
    static List<EmblemPixels> of(House house) {
        Identifier file = WizardingCraft.id("textures/gui/sprites/emblem/" + house.asString() + ".png");
        List<EmblemPixels> dots = new ArrayList<>();
        try (InputStream stream = MinecraftClient.getInstance().getResourceManager().open(file); NativeImage picture = NativeImage.read(stream)) {
            int width = picture.getWidth();
            int height = picture.getHeight();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int abgr = picture.getColor(x, y);
                    if (ColorHelper.Abgr.getAlpha(abgr) > 127) {
                        int rgb = ColorHelper.Abgr.getRed(abgr) << 16 | ColorHelper.Abgr.getGreen(abgr) << 8 | ColorHelper.Abgr.getBlue(abgr);
                        dots.add(new EmblemPixels((x + 0.5) * 2.0 / width - 1.0, 1.0 - (y + 0.5) * 2.0 / height, inLight(rgb, house)));
                    }
                }
            }
        } catch (IOException e) {
            WizardingCraft.LOGGER.warn("Could not read {}", file, e);
        }
        return dots;
    }

    /** What is dark in the picture burns in the colour of the House. */
    private static int inLight(int rgb, House house) {
        float brightest = Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF)) / 255.0F;
        return brightest < DARK ? Ease.mix(house.baseColor(), house.shadowColor(), 0.6F - brightest) : rgb;
    }
}
