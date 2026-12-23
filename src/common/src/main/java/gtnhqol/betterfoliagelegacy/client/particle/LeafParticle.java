package gtnhqol.betterfoliagelegacy.client.particle;

import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.LeafFlight;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class LeafParticle extends SpriteParticle {

    private final LeafFlight flight;

    LeafParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite picture, int color) {
        super(level, x, y, z, picture);
        flight = new LeafFlight(new Random());
        lifetime = flight.lifetime;
        quadSize = flight.size;
        yd = flight.yd;
        setColor((color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        if (!BFConfig.ENABLED.on() || !BFConfig.FALLING_ENABLED.on()) {
            remove();
            return;
        }
        age = flight.tick(age, onGround, xd, zd);
        alpha = Math.max(0, Math.min(1, flight.alpha));
        roll = flight.rotation;
        xd = flight.xd;
        yd = flight.yd;
        zd = flight.zd;
    }

    @Override
    protected float getU0() {
        return flight != null && flight.mirrored ? super.getU1() : super.getU0();
    }

    @Override
    protected float getU1() {
        return flight != null && flight.mirrored ? super.getU0() : super.getU1();
    }
}
