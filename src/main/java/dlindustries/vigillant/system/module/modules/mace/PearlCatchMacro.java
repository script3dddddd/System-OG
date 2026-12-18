package dlindustries.vigillant.system.module.modules.mace;

import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.KeybindSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.KeyUtils;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public final class PearlCatchMacro extends Module implements TickListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), -1, false)
      .setDescription(EncryptedString.of("Starts the macro, throws the pearl and wind charges it back"));
   private final NumberSetting pearlSlot = new NumberSetting(EncryptedString.of("Pearl Slot"), 1.0, 9.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Hotbar slot 1-9 that holds the ender pearl"));
   private final NumberSetting windChargeSlot = new NumberSetting(EncryptedString.of("Wind Charge Slot"), 1.0, 9.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("Hotbar slot 1-9 that holds the wind charge"));
   private final NumberSetting throwDelay = new NumberSetting(EncryptedString.of("Throw Delay"), 0.0, 20.0, 3.0, 1.0)
      .setDescription(EncryptedString.of("Ticks to wait after the pearl throw before the wind charge, this is the only delay left"));
   private final BooleanSetting switchBack = new BooleanSetting(EncryptedString.of("Switch Back"), true)
      .setDescription(EncryptedString.of("Returns to the slot you were holding once the wind charge is out"));
   private static final int KEY_WAIT_TICKS = 2;
   private static final int TIMEOUT_TICKS = 60;
   private static final int STAGE_IDLE = 0;
   private static final int STAGE_PEARL = 1;
   private static final int STAGE_WAIT = 2;
   private static final int STAGE_WIND = 3;
   private static final int STAGE_BACK = 4;
   private int stage = 0;
   private int clock;
   private int previousSlot;
   private int timeout;
   private int pendingSlot = -1;
   private int keyCooldown;

   public PearlCatchMacro() {
      super(EncryptedString.of("Pearl Catch Macro"), EncryptedString.of("Throws a pearl and wind charges it back for you"), -1, Category.mace);
      this.addSettings(new Setting[]{this.activateKey, this.pearlSlot, this.windChargeSlot, this.throwDelay, this.switchBack});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      if (this.mc.player != null && this.switchBack.getValue() && this.previousSlot != -1 && this.mc.player.getInventory().selectedSlot != this.previousSlot) {
         this.pressHotbarKey(this.previousSlot);
      }

      this.reset();
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.currentScreen == null && this.mc.player != null) {
         if (this.stage == 0) {
            if (this.activateKey.getKey() != -1 && KeyUtils.isKeyPressed(this.activateKey.getKey())) {
               if (this.hasBothItems()) {
                  this.previousSlot = this.mc.player.getInventory().selectedSlot;
                  this.clock = 0;
                  this.stage = 1;
               }
            }
         } else if (!this.hasBothItems()) {
            this.reset();
         } else if (++this.timeout > 60) {
            this.reset();
         } else if (this.stage == 1) {
            if (this.selectSlot(this.pearlSlot.getValueInt() - 1)) {
               this.rightClick();
               this.selectSlot(this.windChargeSlot.getValueInt() - 1);
               this.clock = 0;
               this.stage = 2;
            }
         } else if (this.stage == 2) {
            if (this.clock < this.throwDelay.getValueInt()) {
               this.clock++;
            } else {
               this.stage = 3;
            }
         } else if (this.stage == 3) {
            if (this.selectSlot(this.windChargeSlot.getValueInt() - 1)) {
               this.rightClick();
               if (this.switchBack.getValue()) {
                  this.selectSlot(this.previousSlot);
               }

               this.stage = 4;
            }
         } else {
            if (!this.switchBack.getValue() || this.selectSlot(this.previousSlot)) {
               this.reset();
            }
         }
      }
   }

   private boolean hasBothItems() {
      return this.hasHotbarItem(Items.ENDER_PEARL) && this.hasHotbarItem(Items.WIND_CHARGE);
   }

   private boolean hasHotbarItem(Item item) {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getStack(i).isOf(item)) {
            return true;
         }
      }

      return false;
   }

   private void rightClick() {
      ActionResult result = this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
      if (result.isAccepted() && result.shouldSwingHand()) {
         this.mc.player.swingHand(Hand.MAIN_HAND);
      }
   }

   private boolean selectSlot(int slot) {
      if (this.mc.player.getInventory().selectedSlot == slot) {
         this.pendingSlot = -1;
         this.keyCooldown = 0;
         return true;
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

   private void reset() {
      this.stage = 0;
      this.clock = 0;
      this.timeout = 0;
      this.previousSlot = -1;
      this.pendingSlot = -1;
      this.keyCooldown = 0;
   }
}
