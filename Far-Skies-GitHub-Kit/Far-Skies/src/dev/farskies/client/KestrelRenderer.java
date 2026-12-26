package dev.farskies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.farskies.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.*;

public final class KestrelRenderer extends EntityRenderer<Kestrel, KestrelRenderer.State> {
  static class State extends EntityRenderState {
    final ItemStackRenderState hull = new ItemStackRenderState();
    float yaw, pitch;
    boolean hideHull;
  }

  final ItemModelResolver models;
  private ItemStack hull;

  public KestrelRenderer(EntityRendererProvider.Context c) {
    super(c);
    models = c.getItemModelResolver();
    shadowRadius = .8f;
  }

  public State createRenderState() {
    return new State();
  }

  public void extractRenderState(Kestrel ship, State s, float t) {
    super.extractRenderState(ship, s, t);
    var mc = net.minecraft.client.Minecraft.getInstance();
    s.hideHull =
        mc.player != null
            && mc.player.getVehicle() == ship
            && mc.options.getCameraType().isFirstPerson();
    if (s.hideHull) return;
    s.yaw = ship.getYRot();
    s.pitch = ship.getXRot();
    if (hull == null) hull = new ItemStack(FarSkies.CORE);
    models.updateForNonLiving(s.hull, hull, ItemDisplayContext.NONE, ship);
  }

  public void submit(State s, PoseStack p, SubmitNodeCollector out, CameraRenderState cam) {
    if (s.hideHull) return;
    p.pushPose();
    p.translate(0, .43, 0);
    p.rotateDegrees(Axis.YP, -s.yaw);
    p.rotateDegrees(Axis.XP, s.pitch);
    p.scale(3.32f, 3.32f, 3.32f);
    s.hull.submit(p, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
    p.popPose();
    super.submit(s, p, out, cam);
  }
}
