package dlindustries.vigillant.system.module.modules.sword;

import dlindustries.vigillant.system.event.events.AttackListener;
import dlindustries.vigillant.system.event.events.PacketSendListener;
import dlindustries.vigillant.system.event.events.PlayerTickEndListener;
import dlindustries.vigillant.system.event.events.PlayerTickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.InventoryUtils;
import dlindustries.vigillant.system.utils.MouseSimulation;
import dlindustries.vigillant.system.utils.WorldUtils;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.OnGroundOnly;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public final class ShieldDisabler extends Module implements AttackListener, PacketSendListener {
   private final NumberSetting switchDelay = new NumberSetting(EncryptedString.of("Switch Delay"), 0.0, 20.0, 1.0, 1.0);
   private final BooleanSetting switchBack = new BooleanSetting(EncryptedString.of("Switch Back"), true);
   private final BooleanSetting stun = new BooleanSetting(EncryptedString.of("Stun"), false)
      .setDescription(EncryptedString.of("Second hit goes out in the same tick"));
   private final BooleanSetting stunSlam = new BooleanSetting(EncryptedString.of("Stun Slam"), true)
      .setDescription(EncryptedString.of("Only runs while holding an axe; axe hit, then mace swap and mace hit on the next tick"));
   private final NumberSetting maceSlot = new NumberSetting(EncryptedString.of("Mace Slot"), 1.0, 9.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Slot 1-9 for mace (for Stun Slam)"));
   private final BooleanSetting clickSimulate = new BooleanSetting(EncryptedString.of("Click Simulation"), true);
   private final BooleanSetting requireHoldAxe = new BooleanSetting(EncryptedString.of("Hold Axe"), false)
      .setDescription(EncryptedString.of("Only start while holding an axe (Stun Slam always requires this)"));
   private final NumberSetting minShieldHold = new NumberSetting(EncryptedString.of("Min Shield Hold"), 0.0, 20.0, 6.0, 1.0)
      .setDescription(EncryptedString.of("Minimum ticks (20 ticks = 1s) the opponent must hold their shield before it gets disabled"));
   private final NumberSetting retryDelay = new NumberSetting(EncryptedString.of("Retry Delay"), 0.0, 60.0, 15.0, 1.0)
      .setDescription(EncryptedString.of("Minimum ticks (20 ticks = 1s) between disable attempts if the shield is still up"));
   public static final int MIN_SHIELD_HOLD_MAX_TICKS = 20;
   public static final int RETRY_DELAY_MAX_TICKS = 60;
   private static final int KEY_WAIT_TICKS = 2;
   private int originalSlot = -1;
   private int switchClock;
   private boolean inStunSequence;
   private int syncedSlot = -1;
   private boolean attackSentThisTick;
   private boolean slotPressedThisTick;
   private boolean slotChangeSentThisTick;
   private boolean tickPacketSentThisTick;
   private long tickCounter;
   private int shieldHoldTicks;
   private int shieldHoldTargetId = -1;
   private int pendingSlot = -1;
   private int keyCooldown;
   private boolean shieldDisabled;
   private long lastAttemptTick = -1L;
   private final PlayerTickListener playerTickListener = new PlayerTickListener() {
      @Override
      public void onPlayerTick() {
         ShieldDisabler.this.tickCounter++;
         if (ShieldDisabler.this.mc.currentScreen != null) {
            ShieldDisabler.this.resetShieldTimer();
         } else if (ShieldDisabler.this.inStunSequence) {
            ShieldDisabler.this.handleStunSequence();
         } else {
            ShieldDisabler.this.handleShieldDisable();
         }
      }
   };
   private final PlayerTickEndListener playerTickEndListener = new PlayerTickEndListener() {
      @Override
      public void onPlayerTickEnd() {
         if ((ShieldDisabler.this.attackSentThisTick || ShieldDisabler.this.slotPressedThisTick || ShieldDisabler.this.slotChangeSentThisTick)
            && !ShieldDisabler.this.tickPacketSentThisTick
            && ShieldDisabler.this.mc.player != null
            && ShieldDisabler.this.mc.getNetworkHandler() != null) {
            ShieldDisabler.this.mc.getNetworkHandler().sendPacket(new OnGroundOnly(ShieldDisabler.this.mc.player.isOnGround()));
         }

         ShieldDisabler.this.attackSentThisTick = false;
         ShieldDisabler.this.slotPressedThisTick = false;
         ShieldDisabler.this.slotChangeSentThisTick = false;
         ShieldDisabler.this.tickPacketSentThisTick = false;
      }
   };

   public ShieldDisabler() {
      super(EncryptedString.of("Shield Disabler"), EncryptedString.of("Automatically disables your opponents shield"), -1, Category.sword);
      this.addSettings(
         new Setting[]{
            this.switchDelay,
            this.switchBack,
            this.stun,
            this.stunSlam,
            this.maceSlot,
            this.clickSimulate,
            this.requireHoldAxe,
            this.minShieldHold,
            this.retryDelay
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(PacketSendListener.class, this);
      this.eventManager.add(PlayerTickListener.class, this.playerTickListener);
      this.eventManager.add(PlayerTickEndListener.class, this.playerTickEndListener);
      this.switchClock = 0;
      this.originalSlot = -1;
      this.inStunSequence = false;
      this.pendingSlot = -1;
      this.keyCooldown = 0;
      this.shieldDisabled = false;
      this.tickCounter = 0L;
      this.lastAttemptTick = -1L;
      this.syncedSlot = this.mc.player != null ? this.mc.player.getInventory().selectedSlot : -1;
      this.attackSentThisTick = false;
      this.slotPressedThisTick = false;
      this.slotChangeSentThisTick = false;
      this.tickPacketSentThisTick = false;
      this.resetShieldTimer();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(PacketSendListener.class, this);
      this.eventManager.remove(PlayerTickListener.class, this.playerTickListener);
      this.eventManager.remove(PlayerTickEndListener.class, this.playerTickEndListener);
      if (this.mc.player != null && this.switchBack.getValue() && this.originalSlot != -1 && this.mc.player.getInventory().selectedSlot != this.originalSlot) {
         this.pressHotbarKey(this.originalSlot);
      }

      this.originalSlot = -1;
      this.pendingSlot = -1;
      this.keyCooldown = 0;
      this.inStunSequence = false;
      this.shieldDisabled = false;
      this.tickCounter = 0L;
      this.lastAttemptTick = -1L;
      this.resetShieldTimer();
      super.onDisable();
   }

   private void handleShieldDisable() {
      if (this.mc.player != null && this.mc.currentScreen == null) {
         if ((this.requireHoldAxe.getValue() || this.stunSlam.getValue()) && !(this.mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            this.restoreOriginalSlotIfNeeded();
            this.resetShieldTimer();
         } else if (!(this.mc.crosshairTarget instanceof EntityHitResult entityHit)) {
            this.resetShieldTimer();
            this.shieldDisabled = false;
            this.restoreOriginalSlotIfNeeded();
         } else {
            Entity entity = entityHit.getEntity();
            if (entity == this.mc.player || !(entity instanceof LivingEntity)) {
               this.resetShieldTimer();
               this.shieldDisabled = false;
               this.restoreOriginalSlotIfNeeded();
            } else if (this.mc.player.isUsingItem()) {
               this.resetShieldTimer();
               this.restoreOriginalSlotIfNeeded();
            } else if (entity instanceof PlayerEntity player) {
               if (WorldUtils.isShieldFacingAway(player)) {
                  this.resetShieldTimer();
                  this.shieldDisabled = false;
                  this.restoreOriginalSlotIfNeeded();
               } else {
                  if (player.isHolding(Items.SHIELD) && player.isBlocking()) {
                     int heldTicks = this.trackShieldHold(player);
                     if (this.lastAttemptTick >= 0L && this.tickCounter - this.lastAttemptTick < (long)this.retryDelay.getValueInt()) {
                        this.restoreOriginalSlotIfNeeded();
                        return;
                     }

                     this.shieldDisabled = false;
                     if (heldTicks < this.minShieldHold.getValueInt()) {
                        this.restoreOriginalSlotIfNeeded();
                        return;
                     }

                     int axeSlot = this.findAxeSlot();
                     if (axeSlot == -1) {
                        this.restoreOriginalSlotIfNeeded();
                        return;
                     }

                     if (this.originalSlot == -1) {
                        this.originalSlot = this.mc.player.getInventory().selectedSlot;
                        this.switchClock = this.switchDelay.getValueInt();
                     }

                     InventoryUtils.setInvSlot(axeSlot);
                     if (this.clickSimulate.getValue()) {
                        MouseSimulation.mouseClick(0);
                     }

                     WorldUtils.hitEntity(player, true);
                     this.attackSentThisTick = true;
                     this.shieldDisabled = true;
                     this.lastAttemptTick = this.tickCounter;
                     if (!this.stun.getValue() && !this.stunSlam.getValue()) {
                        this.restoreOriginalSlot();
                     } else {
                        this.inStunSequence = true;
                        if (!this.stunSlam.getValue()) {
                           this.handleStunSequence();
                        }
                     }
                  } else {
                     this.shieldDisabled = false;
                     this.resetShieldTimer();
                     this.restoreOriginalSlotIfNeeded();
                  }
               }
            } else {
               this.resetShieldTimer();
               this.shieldDisabled = false;
               this.restoreOriginalSlotIfNeeded();
            }
         }
      }
   }

   private int trackShieldHold(PlayerEntity player) {
      if (this.shieldHoldTargetId != player.getId()) {
         this.shieldHoldTargetId = player.getId();
         this.shieldHoldTicks = 1;
      } else if (this.shieldHoldTicks < Integer.MAX_VALUE) {
         this.shieldHoldTicks++;
      }

      return this.shieldHoldTicks;
   }

   private void resetShieldTimer() {
      this.shieldHoldTicks = 0;
      this.shieldHoldTargetId = -1;
   }

   private void restoreOriginalSlotIfNeeded() {
      if (this.originalSlot != -1) {
         this.restoreOriginalSlot();
      }
   }

   private void handleStunSequence() {
      if (this.mc.player == null) {
         this.resetSequence();
      } else {
         if (this.stunSlam.getValue()) {
            int maceSlotIndex = this.maceSlot.getValueInt() - 1;
            if (maceSlotIndex < 0 || maceSlotIndex > 8) {
               this.restoreOriginalSlot();
               this.resetSequence();
               return;
            }

            InventoryUtils.setInvSlot(maceSlotIndex);
         }

         if (this.mc.crosshairTarget instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            if (entity != null) {
               if (this.clickSimulate.getValue()) {
                  MouseSimulation.mouseClick(0);
               }

               WorldUtils.hitEntity(entity, true);
               this.attackSentThisTick = true;
            }
         }

         this.restoreOriginalSlot();
         this.resetSequence();
      }
   }

   private void resetSequence() {
      this.inStunSequence = false;
      this.lastAttemptTick = this.tickCounter;
      this.resetShieldTimer();
   }

   private void restoreOriginalSlot() {
      if (this.originalSlot != -1) {
         if (!this.switchBack.getValue()) {
            this.originalSlot = -1;
            this.switchClock = 0;
         } else if (this.switchDelay.getValueInt() > 0 && this.switchClock > 0) {
            this.switchClock--;
         } else {
            if (this.selectSlot(this.originalSlot)) {
               this.originalSlot = -1;
               this.switchClock = 0;
            }
         }
      }
   }

   private int findAxeSlot() {
      int selected = this.mc.player.getInventory().selectedSlot;
      if (this.mc.player.getInventory().getStack(selected).getItem() instanceof AxeItem) {
         return selected;
      } else {
         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getStack(i).getItem() instanceof AxeItem) {
               return i;
            }
         }

         return -1;
      }
   }

   private boolean selectSlot(int slot) {
      if (this.mc.player.getInventory().selectedSlot == slot) {
         this.pendingSlot = -1;
         this.keyCooldown = 0;
         return this.syncedSlot == slot;
      } else if (this.pendingSlot == slot && this.keyCooldown > 0) {
         this.keyCooldown--;
         return false;
      } else {
         this.pressHotbarKey(slot);
         this.pendingSlot = slot;
         this.keyCooldown = 2;
         return false;
      }
   }

   private void pressHotbarKey(int slot) {
      this.slotPressedThisTick = true;
      KeyBinding binding = this.mc.options.hotbarKeys[slot];
      if (binding.isUnbound()) {
         this.mc.player.getInventory().selectedSlot = slot;
      } else {
         Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         KeyBinding.setKeyPressed(key, true);
         KeyBinding.onKeyPressed(key);
         KeyBinding.setKeyPressed(key, false);
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof PlayerMoveC2SPacket) {
         this.tickPacketSentThisTick = true;
      } else if (event.packet instanceof UpdateSelectedSlotC2SPacket slotPacket) {
         this.syncedSlot = slotPacket.getSelectedSlot();
         this.slotChangeSentThisTick = true;
      }
   }

   @Override
   public void onAttack(AttackListener.AttackEvent event) {
      if (GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 0) != 1) {
         event.cancel();
      } else {
         this.attackSentThisTick = true;
      }
   }
}
