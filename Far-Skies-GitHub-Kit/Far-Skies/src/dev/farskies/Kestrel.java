package dev.farskies;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class Kestrel extends Entity {
  boolean locked;
  int empty;

  public Kestrel(EntityType<? extends Kestrel> t, Level l) {
    super(t, l);
    setNoGravity(true);
  }

  protected void defineSynchedData(SynchedEntityData.Builder d) {}

  protected void addAdditionalSaveData(ValueOutput v) {}

  protected void readAdditionalSaveData(ValueInput v) {
    setNoGravity(true);
  }

  public boolean hurtServer(ServerLevel l, DamageSource d, float a) {
    return false;
  }

  protected InterpolationHandler createInterpolationHandler() {
    return LinearInterpolationHandler.create(this, 2);
  }

  protected boolean canAddPassenger(Entity e) {
    return e instanceof Player && getPassengers().isEmpty();
  }

  public boolean isPickable() {
    return false;
  }

  protected void removePassenger(Entity e) {
    super.removePassenger(e);
    if (e instanceof ServerPlayer p && p.isAlive() && !p.isCreative() && !locked) {
      p.resetFallDistance();
      p.addEffect(
          new MobEffectInstance(
              MobEffects.SLOW_FALLING,
              (p.getY() > 150 || Math.abs(p.getX()) > 2000000) ? 6000 : 180,
              0,
              false,
              false,
              true));
    }
  }

  public void tick() {
    super.tick();
    if (!(level() instanceof ServerLevel world)) return;
    if (!(getFirstPassenger() instanceof ServerPlayer p) || !p.isAlive()) {
      if (++empty > 6) discard();
      return;
    }
    empty = 0;
    resetFallDistance();
    p.resetFallDistance();
    if (tickCount % 10 == 1) Expedition.report(p, false);
    if (locked) {
      setDeltaMovement(Vec3.ZERO);
      return;
    }
    var k = p.getLastClientInput();
    double a = Math.toRadians(p.getYRot());
    double f = (k.forward() ? 1 : 0) - (k.backward() ? 1 : 0),
        s = (k.right() ? 1 : 0) - (k.left() ? 1 : 0);
    Vec3 wish =
        p.getLookAngle()
            .scale(f)
            .add(-Math.cos(a) * s * .82, k.jump() ? .96 : 0, -Math.sin(a) * s * .82);
    if (wish.lengthSqr() > 1) wish = wish.normalize();
    var layout = SeamLayout.of(world);
    boolean orbit = layout != null && layout.inSpace(getBlockX(), getBlockZ());
    double speed = orbit ? (k.sprint() ? 2.8 : 1.45) : (k.sprint() ? 1.35 : .78);
    Vec3 v = getDeltaMovement().lerp(wish.scale(speed), wish.lengthSqr() < .001 ? .31 : .19);
    if (v.lengthSqr() < .00015) v = Vec3.ZERO;
    if (!orbit && v.y < 0 && getY() < world.getMinY() + 4) v = new Vec3(v.x, .16, v.z);
    if (!world.hasChunkAt(blockPosition().offset((int) (v.x * 4), 0, (int) (v.z * 4))))
      v = new Vec3(0, v.y, 0);
    setYRot(getYRot() + Mth.wrapDegrees(p.getYRot() - getYRot()) * .28f);
    setXRot(Mth.lerp(.18f, getXRot(), (float) Math.clamp(-v.y * 13, -25, 25)));
    setDeltaMovement(v);
    move(MoverType.SELF, v);
    if (v.lengthSqr() > .09 && tickCount % 3 == 0)
      world.sendParticles(
          ParticleTypes.END_ROD,
          getX() + Math.sin(a) * 1.42,
          getY() + .45,
          getZ() - Math.cos(a) * 1.42,
          2,
          .13,
          .04,
          .13,
          .018);
  }
}
