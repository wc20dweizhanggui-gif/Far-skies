package dev.farskies.mixin;

import dev.cubism.cube.SeamLayout;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SeamLayout.class, remap = false)
public interface SeamAccess {
  @Accessor("SERVER_LEVELS")
  static Map<ResourceKey<Level>, SeamLayout> farskies$shapes() {
    throw new AssertionError();
  }
}
