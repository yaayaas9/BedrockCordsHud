package yousef.cordshud.mixin;

import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.session.cache.PreferencesCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Geyser starts everyone with the game's own coordinates on. Start with them off, so they don't blink on while joining. */
@Mixin(value = PreferencesCache.class, remap = false)
public abstract class PreferencesCacheMixin {
    @Shadow
    private boolean prefersShowCoordinates;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cordshud$startOff(GeyserSession session, CallbackInfo ci) {
        prefersShowCoordinates = false;
    }
}
