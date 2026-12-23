package gtnhqol.betterfoliagelegacy.core;

import java.util.ArrayList;
import java.util.List;

/** What one block should look like. */
public final class Mesh {

    public enum Base {
        /** The block's own model, unchanged. */
        KEEP,
        /** Nothing but the quads here. */
        NONE,
        /** Grass whose sides show the top texture. */
        CONNECTED_GRASS,
        /** Every face shows {@link #snowSprite}. */
        SNOWED,
        /** The model of the block at this offset, drawn here (dirt below grass). */
        OTHER_BLOCK
    }

    public Base base = Base.KEEP;
    public int dx, dy, dz;
    public Object snowSprite;
    public final List<Quad> quads = new ArrayList<>();

    private float x, y, z, u, v;
    private int color, light;
    private Quad open;
    private int corner;
    Object sprite;

    final int originX, originY, originZ;

    public Mesh(int originX, int originY, int originZ) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public boolean unchanged() {
        return base == Base.KEEP && quads.isEmpty();
    }

    /** Colour (RGB) and packed light of the vertices that follow. */
    void shade(int rgb, int packedLight) {
        color = 0xFF000000 | rgb;
        light = packedLight;
    }

    /** Adds one corner in world coordinates; every fourth closes a quad. */
    void vertex(double px, double py, double pz, double pu, double pv) {
        if (open == null) {
            open = new Quad();
            open.sprite = sprite;
            corner = 0;
        }
        x = (float) (px - originX);
        y = (float) (py - originY);
        z = (float) (pz - originZ);
        u = (float) pu;
        v = (float) pv;
        open.pos[corner * 3] = x;
        open.pos[corner * 3 + 1] = y;
        open.pos[corner * 3 + 2] = z;
        open.uv[corner * 2] = u;
        open.uv[corner * 2 + 1] = v;
        open.color[corner] = color;
        open.light[corner] = light;
        if (++corner == 4) {
            if (open.sprite != null) {
                quads.add(open);
            }
            open = null;
        }
    }
}
