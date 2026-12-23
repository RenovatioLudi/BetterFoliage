package gtnhqol.betterfoliagelegacy.fabric;

//#if 1.20.1
//#elif 1.21.1
//#elif <=26.2
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

/** Keeps the game from darkening a quad by the way it faces. */
final class Shading {

    static void none(QuadEmitter emitter) {
        emitter.diffuseShade(false);
    }

    private Shading() {
    }
}
//#else
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.core.Direction;

/** Keeps the game from darkening a quad by the way it faces. */
final class Shading {

    static void none(QuadEmitter emitter) {
        emitter.shadeDirectionOverride(Direction.UP);
    }

    private Shading() {
    }
}
//#endif
