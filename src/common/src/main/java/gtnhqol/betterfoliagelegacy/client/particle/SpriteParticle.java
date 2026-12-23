package gtnhqol.betterfoliagelegacy.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;
//#if <=1.21.1
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
//#else
import net.minecraft.client.particle.SingleQuadParticle;
//#endif

/** A still, see-through particle with one picture, moved by its subclass. */
//#if <=1.21.1
abstract class SpriteParticle extends TextureSheetParticle {
//#else
abstract class SpriteParticle extends SingleQuadParticle {
//#endif

    private static final double HALF_HEIGHT = 0.1;

    SpriteParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite picture) {
        //#if <=1.21.1
        super(level, x, y, z);
        setSprite(picture);
        //#else
        super(level, x, y, z, picture);
        //#endif
        // the game's constructor adds a random push; the original particles start still
        xd = 0;
        yd = 0;
        zd = 0;
        gravity = 0;
        // a 1.7.10 particle's position is the middle of its box, not the bottom
        setBoundingBox(getBoundingBox().move(0, -HALF_HEIGHT, 0));
    }

    @Override
    protected void setLocationFromBoundingbox() {
        super.setLocationFromBoundingbox();
        y += HALF_HEIGHT;
    }

    /**
     * Moves like a 1.7.10 particle. A block it is already inside doesn't hold it (a soul starts inside soul sand),
     * and bumping into something never freezes it for good.
     */
    @Override
    public void move(double dx, double dy, double dz) {
        Vec3 moved = new Vec3(dx, dy, dz);
        AABB box = getBoundingBox();
        if (hasPhysics && !level.getBlockCollisions(null, box).iterator().hasNext()) {
            moved = Entity.collideBoundingBox((Entity) null, moved, box, level, List.of());
        }
        setBoundingBox(box.move(moved));
        setLocationFromBoundingbox();
        onGround = dy != moved.y && dy < 0;
        if (dx != moved.x) {
            xd = 0;
        }
        if (dz != moved.z) {
            zd = 0;
        }
    }

    //#if <=1.21.1
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    //#else
    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
    //#endif
}
