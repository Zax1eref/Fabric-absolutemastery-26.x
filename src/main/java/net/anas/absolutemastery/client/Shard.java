package net.anas.absolutemastery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.Set;

/** A box that can get narrower towards its end and lean back, for blades, plates and wings. It grows along -y. */
public final class Shard extends ModelPart.Cube {
    /** What a side looks like: a square of the texture that is stretched over it, base at the top. */
    enum Panel {
        PLATE, BLADE, CRYSTAL, VENT, CORE, LIGHT, ENERGY, EDGE, RING, LEAF
    }

    /** Shared by all shards of a model. */
    static final class Flow {
        float time;
        /** Leans up into the light: the side of an item that a player sees is the dark one. */
        boolean lit;
    }

    private record Side(Vector3f[] corners, Vector3f normal, Panel panel) {
    }

    private final Panel panel;
    private final Flow flow;
    private final boolean glow;
    private final int color;
    private final float phase;
    private final Side[] sides;

    /**
     * @param flow null for the solid part, which has the colors of the texture
     * @param from where along the whole piece this one starts, so that light runs through all of it
     */
    Shard(Panel panel, Flow flow, boolean glow, int color, float from, float w, float h, float d, float topW, float topD, float lean) {
        super(0, 0, -w / 2, -h, -d / 2, w, h, d, 0, 0, 0, false, 1, 1, Set.of());
        this.panel = panel;
        this.flow = flow;
        this.glow = glow;
        this.color = color;
        this.phase = from;
        if (h < 0) { // points down: seen from the other side
            w = -w;
            topW = -topW;
        }
        Vector3f[] base = square(w, d, 0, 0);
        Vector3f[] top = square(topW, topD, -h, lean);
        this.sides = new Side[]{side(base[0], base[1], top[1], top[0]), side(base[1], base[2], top[2], top[1]), side(base[2], base[3], top[3], top[2]), side(base[3], base[0], top[0], top[3]),
                side(top[0], top[1], top[2], top[3])};
    }

    private static Vector3f[] square(float w, float d, float y, float z) {
        return new Vector3f[]{new Vector3f(-w / 2, y, z - d / 2), new Vector3f(w / 2, y, z - d / 2), new Vector3f(w / 2, y, z + d / 2), new Vector3f(-w / 2, y, z + d / 2)};
    }

    private Side side(Vector3f... corners) {
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
        // the pattern of a plate has no room on its narrow sides
        boolean narrow = Math.min(corners[0].distance(corners[1]), corners[1].distance(corners[2])) < 2.1F;
        return new Side(corners, normal.lengthSquared() == 0 ? normal.set(0, -1, 0) : normal.normalize(), narrow && this.panel == Panel.PLATE ? Panel.EDGE : this.panel);
    }

    @Override
    public void compile(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        Vector3f at = new Vector3f();
        Vector3f normal = new Vector3f();
        for (Side side : this.sides) {
            float u = side.panel.ordinal() % 4 / 4F;
            float v = side.panel.ordinal() / 4 / 4F;
            pose.transformNormal(side.normal, normal);
            if (this.flow.lit) {
                normal.mul(0.5F).add(0, 1, 0).normalize();
            }
            for (int i = 0; i < 4; i++) {
                Vector3f corner = side.corners[i];
                pose.pose().transformPosition(corner.x / 16, corner.y / 16, corner.z / 16, at);
                buffer.addVertex(at.x, at.y, at.z, this.glow ? this.light(this.phase - corner.y, color) : color,
                        u + (i == 0 || i == 3 ? 0.002F : 0.248F), v + (i < 2 ? 0.002F : 0.248F), overlay, light, normal.x, normal.y, normal.z);
            }
        }
    }

    /** Slow waves of light run from the body to the tips. */
    private int light(float along, int fade) {
        float wave = 0.8F + 0.2F * Mth.sin(along * 0.45F - this.flow.time * 0.2F);
        return ARGB.multiply(fade, ARGB.color(255, (int) (ARGB.red(this.color) * wave), (int) (ARGB.green(this.color) * wave), (int) (ARGB.blue(this.color) * wave)));
    }
}
