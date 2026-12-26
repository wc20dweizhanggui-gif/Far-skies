package dev.farskies.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.farskies.client.Preferences;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
abstract class FlightDistance {
  @ModifyReturnValue(method = "getEffectiveRenderDistance", at = @At("RETURN"))
  private int farskies$limit(int v) {
    return Preferences.limit(v);
  }
}
