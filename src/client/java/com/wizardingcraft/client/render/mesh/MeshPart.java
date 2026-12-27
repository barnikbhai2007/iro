package com.wizardingcraft.client.render.mesh;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.ColorHelper;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * One rigid piece of a {@link Mesh}. Its fields say how far it has moved from its resting pose, and
 * whoever draws the mesh sets them just before.
 */
public final class MeshPart {
    /** How a face is drawn. Every kind goes into a render layer of its own. */
    enum Surface {
        SOLID, GLOW, GLASS
    }

    /** Normal first, then position and texture spot of each corner. */
    static final int CORNER = 5;
    static final int QUAD = 3 + 4 * CORNER;

    private static final float UNIT = 1.0F / 16.0F;
    private static final int WHITE = 0xFFFFFFFF;

    public final String name;
    private final Vector3f pivot;
    private final Map<Surface, float[]> faces;
    private final List<MeshPart> children;

    /** Turns around the pivot, in radians. */
    public float pitch;
    public float yaw;
    public float roll;
    /** Moves it, in sixteenths of a block. */
    public float x;
    public float y;
    public float z;
    public float scale = 1.0F;
    public boolean visible = true;
    /** Multiplies its colours and those of its children, as ARGB. */
    public int tint = WHITE;
    /** Multiplies its own colours alone. What hangs on it keeps its own. */
    public int dye = WHITE;

    MeshPart(String name, Vector3f pivot, Map<Surface, float[]> faces, List<MeshPart> children) {
        this.name = name;
        this.pivot = pivot;
        this.faces = faces;
        this.children = children;
    }

    public void turn(float pitch, float yaw, float roll) {
        this.pitch = pitch;
        this.yaw = yaw;
        this.roll = roll;
    }

    public void move(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Back to the resting pose. */
    void reset() {
        turn(0.0F, 0.0F, 0.0F);
        move(0.0F, 0.0F, 0.0F);
        scale = 1.0F;
        visible = true;
        tint = WHITE;
        dye = WHITE;
        children.forEach(MeshPart::reset);
    }

    void forEach(Consumer<MeshPart> action) {
        action.accept(this);
        children.forEach(child -> child.forEach(action));
    }

    boolean has(Surface surface) {
        return faces.containsKey(surface) || children.stream().anyMatch(child -> child.has(surface));
    }

    /** Moves the drawing position to where this part's pivot is, turned the way the part is turned. */
    public void applyTo(MatrixStack matrices) {
        matrices.translate((pivot.x + x) * UNIT, (pivot.y + y) * UNIT, (pivot.z + z) * UNIT);
        if (pitch != 0.0F || yaw != 0.0F || roll != 0.0F) {
            matrices.multiply(new Quaternionf().rotationZYX(roll, yaw, pitch));
        }
        if (scale != 1.0F) {
            matrices.scale(scale, scale, scale);
        }
    }

    void draw(MatrixStack matrices, VertexConsumer out, Surface surface, int light, int overlay, int color) {
        if (!visible) {
            return;
        }
        int tinted = tint == WHITE ? color : ColorHelper.Argb.mixColor(color, tint);
        matrices.push();
        applyTo(matrices);
        float[] quads = faces.get(surface);
        if (quads != null) {
            draw(matrices.peek(), out, quads, surface == Surface.GLOW ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light, overlay,
                    dye == WHITE ? tinted : ColorHelper.Argb.mixColor(tinted, dye));
        }
        for (MeshPart child : children) {
            child.draw(matrices, out, surface, light, overlay, tinted);
        }
        matrices.pop();
    }

    private static void draw(MatrixStack.Entry entry, VertexConsumer out, float[] quads, int light, int overlay, int color) {
        Matrix4f place = entry.getPositionMatrix();
        Vector3f normal = new Vector3f();
        Vector3f corner = new Vector3f();
        for (int quad = 0; quad < quads.length; quad += QUAD) {
            entry.transformNormal(quads[quad], quads[quad + 1], quads[quad + 2], normal);
            for (int at = quad + 3; at < quad + QUAD; at += CORNER) {
                place.transformPosition(quads[at], quads[at + 1], quads[at + 2], corner);
                out.vertex(corner.x, corner.y, corner.z, color, quads[at + 3], quads[at + 4], overlay, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
