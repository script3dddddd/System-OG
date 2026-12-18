package dlindustries.vigillant.system.module.modules.sword;

import dlindustries.vigillant.system.event.events.AttackListener;
import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.MinMaxSetting;
import dlindustries.vigillant.system.module.setting.ModeSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.MouseSimulation;
import dlindustries.vigillant.system.utils.TimerUtils;
import dlindustries.vigillant.system.utils.WorldUtils;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import org.lwjgl.glfw.GLFW;

public final class TriggerBot extends Module implements TickListener, AttackListener {
   private final ModeSetting<TriggerBot.Mode> mode;
   private final BooleanSetting inScreen;
   private final BooleanSetting whileUse;
   private final BooleanSetting onLeftClick;
   private final MinMaxSetting swordDelay;
   private final MinMaxSetting axeDelay;
   private final MinMaxSetting maceDelay;
   private final BooleanSetting checkShield;
   private final BooleanSetting onlyCritSword;
   private final BooleanSetting onlyCritAxe;
   private final BooleanSetting swing;
   private final BooleanSetting whileAscend;
   private final BooleanSetting clickSimulation;
   private final BooleanSetting strayBypass;
   private final BooleanSetting allEntities;
   private final BooleanSetting useShield;
   private final NumberSetting shieldTime;
   private final BooleanSetting sticky;
   private static final long SHIELD_LOWER_DELAY_MS = 100L;
   private static final long USE_RELEASE_DELAY_MS = 100L;
   private final TimerUtils timer;
   private final TimerUtils shieldReleaseTimer;
   private final TimerUtils useReleaseTimer;
   private boolean wasUsingItem;
   private int currentSwordDelay;
   private int currentAxeDelay;
   private int currentMaceDelay;
   private boolean isMaceAttack;

   public TriggerBot() {
      super(EncryptedString.of("Trigger Bot"), EncryptedString.of("Automatically hits players for you"), -1, Category.sword);
      this.mode = new ModeSetting<>(EncryptedString.of("Mode"), TriggerBot.Mode.WEAPONS, Mode.class);
      this.inScreen = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Work In Screen"), false)).setDescription(EncryptedString.of("Will trigger even if youre inside a screen"));
      this.whileUse = (BooleanSetting)(new BooleanSetting(EncryptedString.of("While Use"), false)).setDescription(EncryptedString.of("Will hit the player no matter if you're eating or blocking with a shield"));
      this.onLeftClick = (BooleanSetting)(new BooleanSetting(EncryptedString.of("On Left Click"), false)).setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
      this.swordDelay = (MinMaxSetting)(new MinMaxSetting(EncryptedString.of("Sword Delay"), (double)0.0F, (double)1000.0F, (double)1.0F, (double)540.0F, (double)550.0F)).setDescription(EncryptedString.of("Delay for swords"));
      this.axeDelay = (MinMaxSetting)(new MinMaxSetting(EncryptedString.of("Axe Delay"), (double)0.0F, (double)1000.0F, (double)1.0F, (double)780.0F, (double)800.0F)).setDescription(EncryptedString.of("Delay for axes"));
      this.maceDelay = (MinMaxSetting)(new MinMaxSetting(EncryptedString.of("Mace Delay"), (double)0.0F, (double)1000.0F, (double)1.0F, (double)540.0F, (double)550.0F)).setDescription(EncryptedString.of("Delay for maces"));
      this.checkShield = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Check Shield"), false)).setDescription(EncryptedString.of("Checks if the player is blocking your hits with a shield (Recommended with Shield Disabler)"));
      this.onlyCritSword = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Only Crit Sword"), false)).setDescription(EncryptedString.of("Only does critical hits with a sword"));
      this.onlyCritAxe = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Only Crit Axe"), false)).setDescription(EncryptedString.of("Only does critical hits with an axe"));
      this.swing = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Swing Hand"), true)).setDescription(EncryptedString.of("Whether to swing the hand or not"));
      this.whileAscend = (BooleanSetting)(new BooleanSetting(EncryptedString.of("While Ascending"), false)).setDescription(EncryptedString.of("Wont hit if you're ascending from a jump, only if on ground or falling"));
      this.clickSimulation = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Click Simulation"), true)).setDescription(EncryptedString.of("Makes the CPS hud think you're legit"));
      this.strayBypass = (BooleanSetting)(new BooleanSetting(EncryptedString.of("bypass mode"), true)).setDescription(EncryptedString.of("Bypasses stray's Anti-TriggerBot and other strict anticheats"));
      this.allEntities = (BooleanSetting)(new BooleanSetting(EncryptedString.of("All Entities"), false)).setDescription(EncryptedString.of("Will attack all entities"));
      this.useShield = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Use Shield"), false)).setDescription(EncryptedString.of("Uses shield if it's in your offhand"));
      this.shieldTime = new NumberSetting(EncryptedString.of("Shield Time"), (double)100.0F, (double)1000.0F, (double)350.0F, (double)1.0F);
      this.sticky = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Same Player"), false)).setDescription(EncryptedString.of("Hits the player that was recently attacked, good for FFA"));
      this.timer = new TimerUtils();
      this.shieldReleaseTimer = new TimerUtils();
      this.useReleaseTimer = new TimerUtils();
      this.isMaceAttack = false;
      this.addSettings(new Setting[]{this.mode, this.inScreen, this.whileUse, this.onLeftClick, this.swordDelay, this.axeDelay, this.maceDelay, this.checkShield, this.whileAscend, this.sticky, this.onlyCritSword, this.onlyCritAxe, this.swing, this.clickSimulation, this.strayBypass, this.allEntities, this.useShield, this.shieldTime});
   }

   public void onEnable() {
      this.currentSwordDelay = this.swordDelay.getRandomValueInt();
      this.currentAxeDelay = this.axeDelay.getRandomValueInt();
      this.currentMaceDelay = this.maceDelay.getRandomValueInt();
      this.shieldReleaseTimer.reset();
      this.useReleaseTimer.reset();
      this.wasUsingItem = false;
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      super.onDisable();
   }

   public void onTick() {
      try {
         if (!this.inScreen.getValue() && this.mc.currentScreen != null) {
            return;
         }

         boolean ownShieldUp = this.useShield.getValue() && this.mc.player.isUsingItem() && this.mc.player.getActiveHand() == Hand.OFF_HAND && this.mc.player.getOffHandStack().getItem() == Items.SHIELD;
         if (!this.whileUse.getValue() && this.mc.player.isUsingItem() && !ownShieldUp) {
            this.useReleaseTimer.reset();
            this.wasUsingItem = true;
            return;
         }

         if (!this.whileUse.getValue() && this.wasUsingItem) {
            this.wasUsingItem = false;
            this.useReleaseTimer.reset();
         }

         if (!this.whileUse.getValue() && !this.useReleaseTimer.delay(100.0F)) {
            return;
         }

         Item item = this.mc.player.getMainHandStack().getItem();
         if (!this.isItemAllowed(item)) {
            return;
         }

         if (this.onLeftClick.getValue() && GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 0) != 1) {
            return;
         }

         boolean offhandFood = this.mc.player.getOffHandStack().getItem().getComponents().contains(DataComponentTypes.FOOD);
         boolean offhandShield = this.mc.player.getOffHandStack().getItem() instanceof ShieldItem;
         boolean rightPressed = GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) == 1;
         if ((offhandFood || offhandShield) && rightPressed && !this.whileUse.getValue()) {
            if (offhandShield) {
               this.shieldReleaseTimer.reset();
            }

            return;
         }

         if (!this.whileUse.getValue() && !this.shieldReleaseTimer.delay(100.0F)) {
            return;
         }

         if (!this.whileAscend.getValue() && (!this.mc.player.isOnGround() && this.mc.player.getVelocity().y > (double)0.0F || !this.mc.player.isOnGround() && this.mc.player.fallDistance <= 0.0F)) {
            return;
         }

         if (item instanceof MaceItem) {
            this.handleMaceMode();
         } else if (item instanceof SwordItem) {
            this.handleSwordMode();
         } else if (item instanceof AxeItem) {
            this.handleAxeMode();
         } else {
            this.handleAllItemsMode();
         }
      } catch (Exception var6) {
      }

   }

   private boolean isItemAllowed(Item item) {
      Mode currentMode = this.mode.getMode();
      if (currentMode == TriggerBot.Mode.MACE) {
         return item instanceof MaceItem;
      } else if (currentMode == TriggerBot.Mode.WEAPONS) {
         return item instanceof SwordItem || item instanceof AxeItem;
      } else if (currentMode != TriggerBot.Mode.MACE_AND_WEAPONS) {
         return true;
      } else {
         return item instanceof MaceItem || item instanceof SwordItem || item instanceof AxeItem;
      }
   }

   private void handleMaceMode() {
      HitResult var2 = this.mc.crosshairTarget;
      if (var2 instanceof EntityHitResult hit) {
         Entity entity = hit.getEntity();
         if (!this.isValidEntity(entity)) {
            return;
         }

         if (entity instanceof PlayerEntity player) {
            if (this.checkShield.getValue() && player.isBlocking() && !WorldUtils.isShieldFacingAway(player)) {
               return;
            }
         }

         if (this.onlyCritSword.getValue() && this.mc.player.fallDistance <= 0.0F) {
            return;
         }

         if (this.timer.delay((float)this.currentMaceDelay)) {
            if (this.releaseShieldBeforeAttack()) {
               return;
            }

            this.isMaceAttack = true;
            WorldUtils.hitEntity(entity, this.swing.getValue());
            if (this.clickSimulation.getValue()) {
               MouseSimulation.mouseClick(0);
            }

            this.isMaceAttack = false;
            this.currentMaceDelay = this.maceDelay.getRandomValueInt();
            this.timer.reset();
         }
      }

   }

   private void handleSwordMode() {
      HitResult var2 = this.mc.crosshairTarget;
      if (var2 instanceof EntityHitResult hit) {
         Entity entity = hit.getEntity();

         assert this.mc.player.getAttacking() != null;

         if (this.sticky.getValue() && entity != this.mc.player.getAttacking()) {
            return;
         }

         if (entity instanceof PlayerEntity || this.strayBypass.getValue() && entity instanceof ZombieEntity || this.allEntities.getValue() && entity != null) {
            if (entity instanceof PlayerEntity) {
               PlayerEntity player = (PlayerEntity)entity;
               if (this.checkShield.getValue() && player.isBlocking() && !WorldUtils.isShieldFacingAway(player)) {
                  return;
               }
            }

            if (this.onlyCritSword.getValue() && this.mc.player.fallDistance <= 0.0F) {
               return;
            }

            if (this.timer.delay((float)this.currentSwordDelay)) {
               if (this.releaseShieldBeforeAttack()) {
                  return;
               }

               WorldUtils.hitEntity(entity, this.swing.getValue());
               if (this.clickSimulation.getValue()) {
                  MouseSimulation.mouseClick(0);
               }

               this.currentSwordDelay = this.swordDelay.getRandomValueInt();
               this.timer.reset();
            } else if (this.useShield.getValue() && this.mc.player.getOffHandStack().getItem() == Items.SHIELD) {
               int useFor = this.shieldTime.getValueInt();
               MouseSimulation.mouseClick(1, useFor);
            }
         }
      }

   }

   private void handleAxeMode() {
      HitResult var2 = this.mc.crosshairTarget;
      if (var2 instanceof EntityHitResult hit) {
         Entity entity = hit.getEntity();
         if (entity instanceof PlayerEntity || this.strayBypass.getValue() && entity instanceof ZombieEntity || this.allEntities.getValue() && entity != null) {
            if (entity instanceof PlayerEntity) {
               PlayerEntity player = (PlayerEntity)entity;
               if (this.checkShield.getValue() && player.isBlocking() && !WorldUtils.isShieldFacingAway(player)) {
                  return;
               }
            }

            if (this.onlyCritAxe.getValue() && this.mc.player.fallDistance <= 0.0F) {
               return;
            }

            if (this.timer.delay((float)this.currentAxeDelay)) {
               if (this.releaseShieldBeforeAttack()) {
                  return;
               }

               WorldUtils.hitEntity(entity, this.swing.getValue());
               if (this.clickSimulation.getValue()) {
                  MouseSimulation.mouseClick(0);
               }

               this.currentAxeDelay = this.axeDelay.getRandomValueInt();
               this.timer.reset();
            } else if (this.useShield.getValue() && this.mc.player.getOffHandStack().getItem() == Items.SHIELD) {
               int useFor = this.shieldTime.getValueInt();
               MouseSimulation.mouseClick(1, useFor);
            }
         }
      }

   }

   private void handleAllItemsMode() {
      HitResult var2 = this.mc.crosshairTarget;
      if (var2 instanceof EntityHitResult entityHit) {
         if (this.mc.crosshairTarget.getType() == Type.ENTITY) {
            Entity entity = entityHit.getEntity();

            assert this.mc.player.getAttacking() != null;

            if (this.sticky.getValue() && entity != this.mc.player.getAttacking()) {
               return;
            }

            if (entity instanceof PlayerEntity || this.strayBypass.getValue() && entity instanceof ZombieEntity || this.allEntities.getValue() && entity != null) {
               if (entity instanceof PlayerEntity) {
                  PlayerEntity player = (PlayerEntity)entity;
                  if (this.checkShield.getValue() && player.isBlocking() && !WorldUtils.isShieldFacingAway(player)) {
                     return;
                  }
               }

               if (this.onlyCritSword.getValue() && this.mc.player.fallDistance <= 0.0F) {
                  return;
               }

               if (this.timer.delay((float)this.currentSwordDelay)) {
                  if (this.releaseShieldBeforeAttack()) {
                     return;
                  }

                  WorldUtils.hitEntity(entity, this.swing.getValue());
                  if (this.clickSimulation.getValue()) {
                     MouseSimulation.mouseClick(0);
                  }

                  this.currentSwordDelay = this.swordDelay.getRandomValueInt();
                  this.timer.reset();
               } else if (this.useShield.getValue() && this.mc.player.getOffHandStack().getItem() == Items.SHIELD) {
                  int useFor = this.shieldTime.getValueInt();
                  MouseSimulation.mouseClick(1, useFor);
               }
            }
         }
      }

   }

   private boolean releaseShieldBeforeAttack() {
      if (this.useShield.getValue() && this.mc.player.getOffHandStack().getItem() == Items.SHIELD && this.mc.player.isBlocking()) {
         MouseSimulation.mouseRelease(1);
         this.shieldReleaseTimer.reset();
         return true;
      } else {
         return false;
      }
   }

   private boolean isValidEntity(Entity entity) {
      return entity instanceof PlayerEntity || this.strayBypass.getValue() && entity instanceof ZombieEntity || this.allEntities.getValue() && entity != null;
   }

   public void onAttack(AttackListener.AttackEvent event) {
      if (GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 0) != 1) {
         event.cancel();
      }

   }

   public boolean isMaceAttackActive() {
      return this.isMaceAttack;
   }

   public static enum Mode {
      MACE("Mace"),
      WEAPONS("Weapons"),
      MACE_AND_WEAPONS("Mace and Weapons"),
      ALL_ITEMS("All Items");

      private final String name;

      private Mode(String name) {
         this.name = name;
      }

      public String toString() {
         return this.name;
      }
   }
}
