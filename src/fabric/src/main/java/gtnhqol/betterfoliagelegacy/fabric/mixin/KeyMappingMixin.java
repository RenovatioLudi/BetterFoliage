package gtnhqol.betterfoliagelegacy.fabric.mixin;

//#if <=1.21.1
import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import java.util.Map;
import java.util.Set;
//#endif
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/**
 * Up to 1.21.1 vanilla gives each key to one mapping only. The settings key must neither take F8 away from another
 * mod nor go without it: the other mapping gets the table entry and ours is told too. From 26.1 on every mapping of
 * a key is told, and this mixin does nothing.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    //#if <=1.21.1

    @Shadow @Final private static Map<String, KeyMapping> ALL;
    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private InputConstants.Key key;
    @Shadow private int clickCount;

    @Unique
    private static final Set<String> betterfoliagelegacy$VANILLA = Set.of(KeyMapping.CATEGORY_MOVEMENT,
            KeyMapping.CATEGORY_MISC, KeyMapping.CATEGORY_MULTIPLAYER, KeyMapping.CATEGORY_GAMEPLAY,
            KeyMapping.CATEGORY_INVENTORY, KeyMapping.CATEGORY_INTERFACE, KeyMapping.CATEGORY_CREATIVE);

    /** Who the game is about to tell. Read before it does, since another mod's mixin may move the entry after. */
    @Unique
    private static KeyMapping betterfoliagelegacy$told;

    /**
     * Hands the table entry to another mapping of the same key, if ours got it. The game's own mapping is preferred:
     * another mod that shares keys this way can be told without holding the entry, and a vanilla mapping can't.
     */
    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void betterfoliagelegacy$yield(CallbackInfo ci) {
        KeyMapping ours = BetterFoliageLegacy.settingsKey;
        if (ours == null) {
            return;
        }
        InputConstants.Key bound = ((KeyMappingMixin) (Object) ours).key;
        if (MAP.get(bound) != ours) {
            return;
        }
        KeyMapping next = null;
        for (KeyMapping other : ALL.values()) {
            if (other != ours && ((KeyMappingMixin) (Object) other).key.equals(bound)) {
                next = other;
                if (betterfoliagelegacy$VANILLA.contains(other.getCategory())) {
                    break;
                }
            }
        }
        if (next != null) {
            MAP.put(bound, next);
        }
    }

    @Inject(method = "click", at = @At("HEAD"))
    private static void betterfoliagelegacy$beforeClick(InputConstants.Key pressed, CallbackInfo ci) {
        betterfoliagelegacy$told = MAP.get(pressed);
    }

    @Inject(method = "click", at = @At("TAIL"))
    private static void betterfoliagelegacy$click(InputConstants.Key pressed, CallbackInfo ci) {
        KeyMapping ours = BetterFoliageLegacy.settingsKey;
        if (ours == null || betterfoliagelegacy$told == ours) {
            return;
        }
        KeyMappingMixin mine = (KeyMappingMixin) (Object) ours;
        if (mine.key.equals(pressed)) {
            mine.clickCount++;
        }
    }

    @Inject(method = "set", at = @At("HEAD"))
    private static void betterfoliagelegacy$beforeSet(InputConstants.Key changed, boolean down, CallbackInfo ci) {
        betterfoliagelegacy$told = MAP.get(changed);
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void betterfoliagelegacy$set(InputConstants.Key changed, boolean down, CallbackInfo ci) {
        KeyMapping ours = BetterFoliageLegacy.settingsKey;
        if (ours != null && betterfoliagelegacy$told != ours
                && ((KeyMappingMixin) (Object) ours).key.equals(changed)) {
            ours.setDown(down);
        }
    }
    //#endif
}
