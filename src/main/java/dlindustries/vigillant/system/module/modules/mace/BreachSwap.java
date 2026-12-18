package dlindustries.vigillant.system.module.modules.mace;

import dlindustries.vigillant.system.event.events.AttackListener;
import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.InventoryUtils;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;

public final class BreachSwap extends Module implements AttackListener, TickListener {
   private final BooleanSetting switchBack = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Switch Back"), true)).setDescription(EncryptedString.of("Switch back to sword after attack"));
   private final NumberSetting switchDelay = (NumberSetting)(new NumberSetting(EncryptedString.of("Switch Delay"), (double)0.0F, (double)5.0F, (double)1.0F, (double)1.0F)).setDescription(EncryptedString.of("Delay after attacking before switching back"));
   private final NumberSetting breachSlot = (NumberSetting)(new NumberSetting(EncryptedString.of("Breach Slot"), (double)1.0F, (double)9.0F, (double)8.0F, (double)1.0F)).setDescription(EncryptedString.of("Slot 1-9 for where you put your breach mace"));
   private static final int KEY_WAIT_TICKS = 2;
   private Phase phase;
   private int originalSlot;
   private int switchTimer;
   private int pendingSlot;
   private int keyCooldown;

   public BreachSwap() {
      super(EncryptedString.of("Breach Swap"), EncryptedString.of("Swaps to selected breach mace slot when attacking with sword"), -1, Category.mace);
      this.phase = BreachSwap.Phase.IDLE;
      this.originalSlot = -1;
      this.pendingSlot = -1;
      this.addSettings(new Setting[]{this.switchBack, this.switchDelay, this.breachSlot});
   }

   public void onEnable() {
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(TickListener.class, this);
      this.resetState();
      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(TickListener.class, this);
      if (this.phase != BreachSwap.Phase.IDLE && this.originalSlot != -1 && this.mc.player != null && this.mc.player.getInventory().selectedSlot != this.originalSlot) {
         this.pressHotbarKey(this.originalSlot);
      }

      this.resetState();
      super.onDisable();
   }

   public void onAttack(AttackListener.AttackEvent event) {
      if (this.phase == BreachSwap.Phase.IDLE) {
         ItemStack currentStack = this.mc.player.getMainHandStack();
         if (currentStack.getItem() instanceof SwordItem) {
            int slotIndex = this.breachSlot.getValueInt() - 1;
            if (this.mc.player.getInventory().getStack(slotIndex).isOf(Items.MACE)) {
               if (this.switchBack.getValue()) {
                  this.originalSlot = this.mc.player.getInventory().selectedSlot;
               }

               InventoryUtils.setInvSlot(slotIndex);
               this.pendingSlot = -1;
               this.keyCooldown = 0;
               if (this.switchBack.getValue() && this.originalSlot != -1) {
                  this.phase = BreachSwap.Phase.WAITING;
                  this.switchTimer = 0;
               } else {
                  this.phase = BreachSwap.Phase.IDLE;
               }

            }
         }
      }
   }

   public void onTick() {
      switch (this.phase.ordinal()) {
         case 0:
            return;
         case 1:
            if (this.switchTimer < this.switchDelay.getValueInt()) {
               ++this.switchTimer;
               return;
            }

            this.phase = BreachSwap.Phase.TO_ORIGINAL;
            break;
         case 2:
            if (this.originalSlot == -1 || this.selectSlot(this.originalSlot)) {
               this.resetState();
            }
      }

   }

   private boolean selectSlot(int slot) {
      if (this.mc.player.getInventory().selectedSlot == slot) {
         this.pendingSlot = -1;
         this.keyCooldown = 0;
         return true;
      } else if (this.pendingSlot == slot && this.keyCooldown > 0) {
         --this.keyCooldown;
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
         InputUtil.Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         KeyBinding.setKeyPressed(key, true);
         KeyBinding.onKeyPressed(key);
         KeyBinding.setKeyPressed(key, false);
      }
   }

   private void resetState() {
      this.phase = BreachSwap.Phase.IDLE;
      this.originalSlot = -1;
      this.switchTimer = 0;
      this.pendingSlot = -1;
      this.keyCooldown = 0;
   }

   private static enum Phase {
      IDLE,
      WAITING,
      TO_ORIGINAL;
   }
}
