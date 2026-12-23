package gtnhqol.betterfoliagelegacy.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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
