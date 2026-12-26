package dev.farskies.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.farskies.*;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = NoiseBasedChunkGenerator.class, priority = 925)
abstract class ExoticTerrain implements Ecology.Access, RockTerrain.Access {
  @Unique private volatile RockTerrain farskies$stone;

  public RockTerrain farskies$rock() {
    return farskies$stone;
  }

  public void farskies$rock(RockTerrain env) {
    farskies$stone = env;
  }

  @Inject(method = "spawnOriginalMobs", at = @At("HEAD"), cancellable = true)
  private void farskies$bare(CallbackInfo ci) {
    if (farskies$stone != null) ci.cancel();
  }

  @Inject(
      method =
          "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;",
      at = @At("HEAD"),
      cancellable = true)
  private void farskies$rocks(
      ChunkAccess chunk,
      Blender blender,
      RandomState random,
      StructureManager manager,
      WorldGenRegion region,
      Set<Holder<Biome>> possible,
      CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
    var rock = farskies$stone;
    if (rock != null) cir.setReturnValue(CompletableFuture.completedFuture(rock.fill(chunk)));
  }

  @Unique private volatile Ecology farskies$ecology;

  public Ecology farskies$get() {
    return farskies$ecology;
  }

  public void farskies$set(Ecology env) {
    farskies$ecology = env;
  }

  @ModifyReturnValue(method = "decorateBiomeResolver", at = @At("RETURN"))
  private NoiseBiomeResolver farskies$zones(NoiseBiomeResolver old) {
    var rock = farskies$stone;
    if (rock != null) return (x, y, z) -> rock.empty;
    return farskies$ecology == null ? old : farskies$ecology.zones(old);
  }

  @ModifyReturnValue(
      method =
          "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;",
      at = @At("RETURN"))
  private CompletableFuture<ChunkAccess> farskies$surface(CompletableFuture<ChunkAccess> original) {
    return farskies$ecology == null ? original : original.thenApply(farskies$ecology::surface);
  }
}
