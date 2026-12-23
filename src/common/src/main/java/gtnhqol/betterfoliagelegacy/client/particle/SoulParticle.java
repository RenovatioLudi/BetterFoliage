package gtnhqol.betterfoliagelegacy.client.particle;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.SoulFlight;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class SoulParticle extends SpriteParticle {

    private final SoulFlight flight;
    private final Random soulRandom = new Random();

    SoulParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite picture) {
        super(level, x, y, z, picture);
        flight = new SoulFlight(soulRandom);
        lifetime = flight.lifetime;
        quadSize = flight.size;
        alpha = flight.alpha;
        yd = flight.yd;
    }

    @Override
    public void tick() {
        super.tick();
        if (!BFConfig.ENABLED.on() || !BFConfig.SOULS_ENABLED.on()) {
            remove();
            return;
        }
        boolean puff = flight.tick(age);
        alpha = Math.max(0, Math.min(1, flight.alpha));
        xd = flight.xd;
        yd = flight.yd;
        zd = flight.zd;
        if (puff) {
            Particles.add(new Puff(level, x, y, z, Sprites.particle(BetterFoliageLegacy.MODID + ":soul_track"),
                    new SoulFlight.Puff(soulRandom, alpha)));
        }
    }

    /** One puff of the trail. */
    private static final class Puff extends SpriteParticle {

        private final SoulFlight.Puff shape;

        Puff(ClientLevel level, double x, double y, double z, TextureAtlasSprite picture, SoulFlight.Puff shape) {
            super(level, x, y, z, picture);
            this.shape = shape;
            lifetime = SoulFlight.PUFF_LIFETIME;
            yd = -0.01;
            quadSize = shape.size;
            roll = shape.rotation;
            oRoll = shape.rotation;
            alpha = 0;
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            if (!BFConfig.ENABLED.on() || !BFConfig.SOULS_ENABLED.on()) {
                remove();
                return;
            }
            shape.tick(age);
            alpha = Math.max(0, Math.min(1, shape.alpha));
            quadSize = shape.size;
            roll = shape.rotation;
        }
    }
}
