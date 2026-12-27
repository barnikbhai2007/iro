package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.house.House;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

import java.util.function.Function;

/** A short cloak in House colours. It hangs from the shoulders, and streams out behind whoever flies. */
public final class RiderCloakFeature<T extends LivingEntity, M extends BipedEntityModel<T>> extends FeatureRenderer<T, M> {
    private static final String SHAPE = "rider_cloak";
    /** From the origin of a model to the soles of its feet, in blocks. */
    private static final float FEET = 1.501F;
    /** How much of the way from the back to straight behind the wind lifts the cloth. */
    private static final float LIFTED = 0.9F;
    private static final float HANGS = 0.06F;

    private final Function<T, House> houseOf;

    public RiderCloakFeature(FeatureRendererContext<T, M> context, Function<T, House> houseOf) {
        super(context);
        this.houseOf = houseOf;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider layers, int light, T wearer, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        if (wearer.isInvisible()) {
            return;
        }
        House house = houseOf.apply(wearer);
        Mesh cloak = Meshes.get(SHAPE).rest();
        int cloth = 0xFF000000 | house.baseColor();
        int trim = 0xFF000000 | house.trimColor();
        cloak.part("yoke").tint = cloth;
        // The trim lies on the cloth, so its colour is divided by the one that it will be multiplied with.
        cloak.part("collar").tint = over(trim, cloth);
        cloak.part("hem").tint = over(trim, cloth);
        blow(cloak, wearer, tickDelta, animationProgress);

        matrices.push();
        getContextModel().body.rotate(matrices);
        matrices.translate(0.0F, FEET, 0.0F);
        matrices.scale(-1.0F, -1.0F, 1.0F);
        cloak.draw(matrices, layers, light, OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        matrices.pop();
    }

    private static int over(int wanted, int under) {
        int mixed = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            mixed = mixed << 8 | Math.min(255, (wanted >> shift & 0xFF) * 255 / Math.max(1, under >> shift & 0xFF));
        }
        return mixed;
    }

    private static void blow(Mesh cloak, LivingEntity wearer, float tickDelta, float time) {
        float rush = 0.0F;
        float lift = HANGS + 0.5F * Math.min(1.0F, wearer.limbAnimator.getSpeed(tickDelta));
        if (wearer.getVehicle() instanceof BroomEntity broom) {
            rush = MathHelper.clamp(broom.rush(tickDelta), 0.0F, 1.2F);
            float back = (90.0F - BroomPose.lean(broom, tickDelta)) * MathHelper.RADIANS_PER_DEGREE;
            lift = HANGS + back * LIFTED * Math.min(1.0F, rush * 1.4F);
        }
        float speed = 0.16F + 0.62F * rush;
        float flap = 0.03F + 0.13F * Math.min(1.0F, rush);
        float seed = wearer.getId() * 1.7F;
        cloak.part("upper").turn(-lift + flap * 0.6F * MathHelper.sin(time * speed + seed), 0.0F, 0.04F * rush * MathHelper.sin(time * speed * 0.7F + seed));
        cloak.part("middle").turn(flap * 1.4F * MathHelper.sin(time * speed + seed - 1.1F), 0.0F, 0.0F);
        cloak.part("lower").turn(flap * 2.0F * MathHelper.sin(time * speed + seed - 2.2F), 0.0F, 0.0F);
    }
}
