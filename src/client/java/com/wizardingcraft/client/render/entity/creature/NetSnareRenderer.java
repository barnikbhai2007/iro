package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.entity.creature.NetSnareEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The net leaves the claws as a bundle and spins itself open on the way. */
public final class NetSnareRenderer extends EntityRenderer<NetSnareEntity> {
    private static final String SHAPE = "net_snare";
    private static final float OPENS = 8.0F;

    public NetSnareRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(NetSnareEntity net, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        float time = net.age + tickDelta;
        Vec3d way = net.getVelocity();
        float open = MathHelper.clamp(time / OPENS, 0.0F, 1.0F);
        Mesh mesh = Meshes.get(SHAPE).rest();
        matrices.push();
        matrices.translate(0.0F, net.getHeight() / 2.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) MathHelper.atan2(way.x, way.z)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) -MathHelper.atan2(way.y, way.horizontalLength())));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(time * 0.55F));
        float size = 0.35F + 1.0F * open;
        matrices.scale(size, size, 1.0F + 0.5F * (1.0F - open));
        mesh.draw(matrices, layers, light);
        matrices.pop();
        super.render(net, yaw, tickDelta, matrices, layers, light);
    }

    @Override
    public Identifier getTexture(NetSnareEntity net) {
        return Meshes.get(SHAPE).texture();
    }
}
