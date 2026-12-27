package com.wizardingcraft.client.vfx.particle;

import com.wizardingcraft.particle.SpellMoteEffect;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

/** Draws a {@link SpellMoteEffect}: full brightness, slowing down, shrinking and changing colour. */
public final class SpellMoteParticle extends SpriteBillboardParticle {
    private static final float BLOCKS_PER_SIZE = 0.1F;
    private static final float DRAG = 0.86F;
    private static final float SIZE_LOST_BY_THE_END = 0.65F;

    private final int color;
    private final int fadeColor;
    private final float opacity;
    private final GlowLayer layer;

    private SpellMoteParticle(ClientWorld world, double x, double y, double z, SpellMoteEffect effect) {
        super(world, x, y, z);
        this.color = effect.color();
        this.fadeColor = effect.fadeColor();
        this.opacity = effect.opacity();
        this.layer = GlowLayer.forOpacity(effect.opacity());
        this.scale = BLOCKS_PER_SIZE * effect.size();
        // A little variety keeps a whole ring or burst from vanishing in the same frame.
        this.maxAge = Math.max(1, Math.round(effect.lifetime() * (0.8F + 0.4F * random.nextFloat())));
        this.velocityMultiplier = DRAG;
        this.collidesWithWorld = false;
        updateAppearance();
    }

    @Override
    public void tick() {
        super.tick();
        updateAppearance();
    }

    @Override
    public float getSize(float tickDelta) {
        return scale * (1.0F - SIZE_LOST_BY_THE_END * MathHelper.clamp((age + tickDelta) / maxAge, 0.0F, 1.0F));
    }

    @Override
    protected int getBrightness(float tint) {
        return LightmapTextureManager.MAX_LIGHT_COORDINATE;
    }

    @Override
    public ParticleTextureSheet getType() {
        return layer;
    }

    private void updateAppearance() {
        float life = (float) age / maxAge;
        int blended = ColorHelper.Argb.lerp(life, color, fadeColor);
        setColor(ColorHelper.Argb.getRed(blended) / 255.0F,
                ColorHelper.Argb.getGreen(blended) / 255.0F,
                ColorHelper.Argb.getBlue(blended) / 255.0F);
        setAlpha(opacity * (1.0F - life * life));
    }

    public record Factory(SpriteProvider sprites) implements ParticleFactory<SpellMoteEffect> {
        @Override
        public SpellMoteParticle createParticle(SpellMoteEffect effect, ClientWorld world, double x, double y, double z,
                                                double velocityX, double velocityY, double velocityZ) {
            SpellMoteParticle particle = new SpellMoteParticle(world, x, y, z, effect);
            particle.setVelocity(velocityX, velocityY, velocityZ);
            particle.setSprite(sprites);
            return particle;
        }
    }
}
