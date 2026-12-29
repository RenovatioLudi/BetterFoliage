package gtnhqol.betterfoliagelegacy.neoforge;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/** Leaves the Sodium mixins out when Sodium is missing, which would otherwise log two warnings at every start. */
public final class SodiumMixins implements IMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (!mixin.contains(".Sodium")) {
            return true;
        }
        try {
            MixinService.getService().getBytecodeProvider().getClassNode(target.replace('/', '.'));
            return true;
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}
