package dev.farskies.mixin;

import dev.farskies.RockTerrain;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChunkGenerator.class)
abstract class BareFeatures {
  @Inject(
      method = {"applyBiomeDecoration", "createReferences"},
      at = @At("HEAD"),
      cancellable = true)
  private void farskies$bare(CallbackInfo ci) {
    if (RockTerrain.of((ChunkGenerator) (Object) this) != null) ci.cancel();
  }

  @Inject(method = "createStructures", at = @At("HEAD"), cancellable = true)
  private void farskies$noStructures(
      HolderGetter.Provider registries,
      ChunkGeneratorStructureState structures,
      StructureManager manager,
      ChunkAccess chunk,
      StructureTemplateManager templates,
      ResourceKey<Level> key,
      CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
    if (RockTerrain.of((ChunkGenerator) (Object) this) != null)
      cir.setReturnValue(CompletableFuture.completedFuture(chunk));
  }
}
