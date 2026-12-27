package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.WandTip;
import com.wizardingcraft.spell.VfxPoint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** One end of an effect, wherever it is right now. Moves smoothly, whether pinned to an entity or not. */
final class LivePoint {
    /** Share of the remaining distance covered each tick after the server moves a point. */
    private static final double CATCH_UP = 0.4;

    private VfxPoint source;
    private Vec3d previous;
    private Vec3d current;

    LivePoint(VfxPoint source) {
        this.source = source;
        this.previous = source.pos();
        this.current = source.pos();
    }

    void moveTo(VfxPoint point) {
        source = point;
    }

    void tick() {
        previous = current;
        if (source.pin() == VfxPoint.Pin.NONE) {
            current = current.lerp(source.pos(), CATCH_UP);
        }
    }

    Vec3d at(float tickDelta) {
        ClientWorld world = MinecraftClient.getInstance().world;
        Entity entity = source.pin() == VfxPoint.Pin.NONE || world == null ? null : world.getEntityById(source.entityId());
        if (entity == null) {
            return previous.lerp(current, tickDelta);
        }
        current = source.pin() == VfxPoint.Pin.WAND
                ? WandTip.of(entity, tickDelta)
                : entity.getLerpedPos(tickDelta).add(0.0, source.height(), 0.0);
        previous = current;
        return current;
    }
}
