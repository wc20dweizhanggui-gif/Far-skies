// Adapted from Cubism 0.5.1 by Coolpick (MIT).
package dev.cubism.client.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.CubismMod;
import dev.cubism.client.gui.CustomizeCubismScreen;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {WorldCreationUiState.class})
public abstract class PresetEditorMixin {
  @Shadow
  public abstract WorldCreationContext getSettings();

  @Inject(
      method = {"getPresetEditor"},
      at = {@At(value = "HEAD")},
      cancellable = true)
  private void cubism$getCubePresetEditor(CallbackInfoReturnable<PresetEditor> cir) {
    if (getSettings() != null
        && getSettings()
            .selectedDimensions()
            .get(LevelStem.OVERWORLD)
            .map(s -> s.type().is(dev.farskies.Galaxy.TYPE))
            .orElse(false)) {
      cir.setReturnValue(null);
      return;
    }
    if (getSettings() != null && dev.cubism.client.gui.GenesisScreen.applies(getSettings())) {
      cir.setReturnValue(dev.cubism.client.gui.GenesisScreen::new);
      return;
    }
    NoiseBasedChunkGenerator generator;
    ChunkGenerator chunkGenerator;
    Optional overworld;
    WorldCreationContext ctx = this.getSettings();
    if (ctx != null
        && (overworld = ctx.selectedDimensions().get(LevelStem.OVERWORLD)).isPresent()
        && (chunkGenerator = ((LevelStem) overworld.get()).generator())
            instanceof NoiseBasedChunkGenerator
        && (generator = (NoiseBasedChunkGenerator) chunkGenerator)
            .generatorSettings()
            .is(CubismMod.SEAM_SETTINGS)) {
      cir.setReturnValue(CustomizeCubismScreen::new);
    }
  }

  @WrapOperation(
      method = {"updatePresetLists"},
      at = {
        @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;")
      })
  private Object cubism$cubeIsCustomizable(
      Map<?, ?> editors, Object key, Operation<Object> original) {
    if (key instanceof Optional<?> o
        && o.orElse(null) instanceof net.minecraft.resources.ResourceKey<?> k
        && k.identifier().getNamespace().equals("farskies")
        && !k.identifier().getPath().equals("galaxy"))
      return (PresetEditor) dev.cubism.client.gui.GenesisScreen::new;
    Optional preset;
    if (key instanceof Optional
        && (preset = (Optional) key).isPresent()
        && CubismMod.CUBE_PRESET.equals(preset.get())) {
      return (PresetEditor) CustomizeCubismScreen::new;
    }
    return original.call(new Object[] {editors, key});
  }
}
