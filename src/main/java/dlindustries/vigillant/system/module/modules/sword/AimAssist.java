package dlindustries.vigillant.system.module.modules.sword;

import dlindustries.vigillant.system.event.events.HudListener;
import dlindustries.vigillant.system.event.events.MouseMoveListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.MinMaxSetting;
import dlindustries.vigillant.system.module.setting.ModeSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.MathUtils;
import dlindustries.vigillant.system.utils.RotationUtils;
import dlindustries.vigillant.system.utils.TimerUtils;
import dlindustries.vigillant.system.utils.WorldUtils;
import dlindustries.vigillant.system.utils.rotation.Rotation;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public final class AimAssist extends Module implements HudListener, MouseMoveListener {
   private final BooleanSetting stickyAim = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Sticky Aim"), false)).setDescription(EncryptedString.of("Aims at the last attacked player"));
   private final BooleanSetting onlyWeapon = new BooleanSetting(EncryptedString.of("Only Weapon"), true);
   private final BooleanSetting mace = new BooleanSetting(EncryptedString.of("Only mace"), true);
   private final BooleanSetting onLeftClick = (BooleanSetting)(new BooleanSetting(EncryptedString.of("On Left Click"), false)).setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final ModeSetting<AimAssist.AimMode> aimAt;
   private final BooleanSetting stopAtTargetVertical;
   private final BooleanSetting stopAtTargetHorizontal;
   private final NumberSetting radius;
   private final BooleanSetting seeOnly;
   private final BooleanSetting lookAtNearest;
   private final NumberSetting fov;
   private final MinMaxSetting pitchSpeed;
   private final MinMaxSetting yawSpeed;
   private final NumberSetting speedChange;
   private final NumberSetting randomization;
   private final BooleanSetting yawAssist;
   private final BooleanSetting pitchAssist;
   private final NumberSetting waitFor;
   private final ModeSetting<AimAssist.LerpMode> lerp;
   private final ModeSetting<AimAssist.PosMode> posMode;
   private final TimerUtils timer;
   private final TimerUtils resetSpeed;
   private boolean move;
   private float pitch;
   private float yaw;

   public AimAssist() {
      super(EncryptedString.of("Aim Assist"), EncryptedString.of("Automatically aims at players for you"), -1, Category.sword);
      this.aimAt = new ModeSetting<>(EncryptedString.of("Aim At"), AimAssist.AimMode.Head, AimMode.class);
      this.stopAtTargetVertical = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Stop at Target Vert"), true)).setDescription(EncryptedString.of("Stops vertically assisting if already aiming at the entity, helps bypass anti-cheat"));
      this.stopAtTargetHorizontal = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Stop at Target Horiz"), false)).setDescription(EncryptedString.of("Stops horizontally assisting if already aiming at the entity, helps bypass anti-cheat"));
      this.radius = new NumberSetting(EncryptedString.of("Radius"), 0.1, (double)6.0F, (double)5.0F, 0.1);
      this.seeOnly = new BooleanSetting(EncryptedString.of("See Only"), true);
      this.lookAtNearest = new BooleanSetting(EncryptedString.of("Look at Nearest"), false);
      this.fov = new NumberSetting(EncryptedString.of("FOV"), (double)5.0F, (double)360.0F, (double)100.0F, (double)1.0F);
      this.pitchSpeed = new MinMaxSetting(EncryptedString.of("Vertical Speed"), (double)0.0F, (double)10.0F, 0.1, (double)2.0F, (double)4.0F);
      this.yawSpeed = new MinMaxSetting(EncryptedString.of("Horizontal Speed"), (double)0.0F, (double)10.0F, 0.1, (double)2.0F, (double)4.0F);
      this.speedChange = (NumberSetting)(new NumberSetting(EncryptedString.of("Speed Delay"), (double)0.0F, (double)1000.0F, (double)250.0F, (double)1.0F)).setDescription(EncryptedString.of("Time in milliseconds to wait after resetting random speed"));
      this.randomization = new NumberSetting(EncryptedString.of("Chance"), (double)0.0F, (double)100.0F, (double)50.0F, (double)1.0F);
      this.yawAssist = new BooleanSetting(EncryptedString.of("Horizontal"), true);
      this.pitchAssist = new BooleanSetting(EncryptedString.of("Vertical"), true);
      this.waitFor = (NumberSetting)(new NumberSetting(EncryptedString.of("Wait on Move"), (double)0.0F, (double)1000.0F, (double)0.0F, (double)1.0F)).setDescription(EncryptedString.of("After you move your mouse aim assist will stop working for the selected amount of time"));
      this.lerp = new ModeSetting<>(EncryptedString.of("Lerp"), AimAssist.LerpMode.Normal, LerpMode.class).setDescription(EncryptedString.of("Linear interpolation to use to rotate"));
      this.posMode = new ModeSetting<>(EncryptedString.of("Pos mode"), AimAssist.PosMode.Normal, PosMode.class).setDescription(EncryptedString.of("Precision of the target position"));
      this.timer = new TimerUtils();
      this.resetSpeed = new TimerUtils();
      this.addSettings(new Setting[]{this.stickyAim, this.onlyWeapon, this.mace, this.onLeftClick, this.aimAt, this.stopAtTargetVertical, this.stopAtTargetHorizontal, this.radius, this.seeOnly, this.lookAtNearest, this.fov, this.pitchSpeed, this.yawSpeed, this.speedChange, this.randomization, this.yawAssist, this.pitchAssist, this.waitFor, this.lerp, this.posMode});
   }

   public void onEnable() {
      this.move = true;
      this.pitch = this.pitchSpeed.getRandomValueFloat();
      this.yaw = this.yawSpeed.getRandomValueFloat();
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(MouseMoveListener.class, this);
      this.timer.reset();
      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(MouseMoveListener.class, this);
      super.onDisable();
   }

   public void onRenderHud(HudListener.HudEvent event) {
      if (this.timer.delay(this.waitFor.getValueFloat()) && !this.move) {
         this.move = true;
         this.timer.reset();
      }

      if (this.mc.player != null && this.mc.currentScreen == null) {
         Item heldItem = this.mc.player.getMainHandStack().getItem();
         if (this.mace.getValue()) {
            if (!(heldItem instanceof MaceItem)) {
               return;
            }
         } else if (this.onlyWeapon.getValue() && !(heldItem instanceof SwordItem) && !(heldItem instanceof AxeItem) && !(heldItem instanceof MaceItem)) {
            return;
         }

         if (!this.onLeftClick.getValue() || GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 0) == 1) {
            PlayerEntity target = WorldUtils.findNearestPlayer(this.mc.player, this.radius.getValueFloat(), this.seeOnly.getValue(), true);
            if (this.stickyAim.getValue()) {
               LivingEntity var5 = this.mc.player.getAttacking();
               if (var5 instanceof PlayerEntity) {
                  PlayerEntity player = (PlayerEntity)var5;
                  if ((double)player.distanceTo(this.mc.player) < this.radius.getValue()) {
                     target = player;
                  }
               }
            }

            if (target != null) {
               if (this.resetSpeed.delay(this.speedChange.getValueFloat())) {
                  this.pitch = this.pitchSpeed.getRandomValueFloat();
                  this.yaw = this.yawSpeed.getRandomValueFloat();
                  this.resetSpeed.reset();
               }

               Vec3d targetPos = this.posMode.isMode(AimAssist.PosMode.Normal) ? target.getPos() : target.getLerpedPos(RenderTickCounter.ONE.getTickDelta(true));
               if (this.aimAt.isMode(AimAssist.AimMode.Chest)) {
                  targetPos = targetPos.add((double)0.0F, (double)-0.5F, (double)0.0F);
               } else if (this.aimAt.isMode(AimAssist.AimMode.Legs)) {
                  targetPos = targetPos.add((double)0.0F, -1.2, (double)0.0F);
               }

               if (this.lookAtNearest.getValue()) {
                  double offsetX = this.mc.player.getX() - target.getX() > (double)0.0F ? 0.29 : -0.29;
                  double offsetZ = this.mc.player.getZ() - target.getZ() > (double)0.0F ? 0.29 : -0.29;
                  targetPos = targetPos.add(offsetX, (double)0.0F, offsetZ);
               }

               Rotation rotation = RotationUtils.getDirection(this.mc.player, targetPos);
               double angleToRotation = RotationUtils.getAngleToRotation(rotation);
               if (!(angleToRotation > (double)this.fov.getValueInt() / (double)2.0F)) {
                  float yawStrength = this.yaw / 50.0F;
                  float pitchStrength = this.pitch / 50.0F;
                  float yaw = this.mc.player.getYaw();
                  float pitch = this.mc.player.getPitch();
                  if (this.lerp.isMode(AimAssist.LerpMode.Smoothstep)) {
                     yaw = (float)this.smoothStepLerp((double)yawStrength, (double)this.mc.player.getYaw(), (double)((float)rotation.yaw()));
                     pitch = (float)this.smoothStepLerp((double)pitchStrength, (double)this.mc.player.getPitch(), (double)((float)rotation.pitch()));
                  }

                  if (this.lerp.isMode(AimAssist.LerpMode.Normal)) {
                     yaw = this.lerp(yawStrength, this.mc.player.getYaw(), (float)rotation.yaw());
                     pitch = this.lerp(pitchStrength, this.mc.player.getPitch(), (float)rotation.pitch());
                  }

                  if (this.lerp.isMode(AimAssist.LerpMode.EaseOut)) {
                     yaw = (float)easeOutBackDegrees((double)this.mc.player.getYaw(), rotation.yaw(), yawStrength * RenderTickCounter.ONE.getLastFrameDuration());
                     pitch = (float)easeOutBackDegrees((double)this.mc.player.getPitch(), rotation.pitch(), pitchStrength * RenderTickCounter.ONE.getLastFrameDuration());
                  }

                  if (MathUtils.randomInt(1, 100) <= this.randomization.getValueInt() && this.move) {
                     if (this.yawAssist.getValue()) {
                        if (this.stopAtTargetHorizontal.getValue()) {
                           HitResult var13 = WorldUtils.getHitResult(this.radius.getValue());
                           if (var13 instanceof EntityHitResult) {
                              EntityHitResult hitResult = (EntityHitResult)var13;
                              if (hitResult.getEntity() == target) {
                                 return;
                              }
                           }
                        }

                        this.mc.player.setYaw(yaw);
                     }

                     if (this.pitchAssist.getValue()) {
                        if (this.stopAtTargetVertical.getValue()) {
                           HitResult var18 = WorldUtils.getHitResult(this.radius.getValue());
                           if (var18 instanceof EntityHitResult) {
                              EntityHitResult hitResult = (EntityHitResult)var18;
                              if (hitResult.getEntity() == target) {
                                 return;
                              }
                           }
                        }

                        this.mc.player.setPitch(pitch);
                     }
                  }

               }
            }
         }
      }
   }

   public float lerp(float delta, float start, float end) {
      return start + MathHelper.wrapDegrees(end - start) * delta;
   }

   public static double easeOutBackDegrees(double start, double end, float speed) {
      double c1 = 1.70158;
      double c3 = 2.70158;
      double x = (double)1.0F - Math.pow((double)1.0F - (double)speed, (double)3.0F);
      return start + MathHelper.wrapDegrees(end - start) * ((double)1.0F + c3 * Math.pow(x - (double)1.0F, (double)3.0F) + c1 * Math.pow(x - (double)1.0F, (double)2.0F));
   }

   public double smoothStepLerp(double delta, double start, double end) {
      delta = Math.max((double)0.0F, Math.min((double)1.0F, delta));
      double t = delta * delta * ((double)3.0F - (double)2.0F * delta);
      double value = start + MathHelper.wrapDegrees(end - start) * t;
      return value;
   }

   public void onMouseMove(MouseMoveListener.MouseMoveEvent event) {
      this.move = false;
      this.timer.reset();
   }

   public static enum PosMode {
      Normal,
      Lerped;
   }

   public static enum AimMode {
      Head,
      Chest,
      Legs;
   }

   public static enum LerpMode {
      Normal,
      Smoothstep,
      EaseOut;
   }
}
