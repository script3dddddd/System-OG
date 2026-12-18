package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.event.events.PlayerTickEndListener;
import dlindustries.vigillant.system.mixin.HandledScreenMixin;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public final class HoverTotem extends Module implements PlayerTickEndListener {
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 20.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("Ticks to wait before swapping. 0 = same tick, 1 = next tick"));
   private final BooleanSetting hotbar = new BooleanSetting(EncryptedString.of("Hotbar"), true)
      .setDescription(EncryptedString.of("Puts a totem in your hotbar as well"));
   private final NumberSetting slot = new NumberSetting(EncryptedString.of("Totem Slot"), 1.0, 9.0, 9.0, 1.0)
      .setDescription(EncryptedString.of("Your preferred hotbar slot for totems"));
   private final BooleanSetting dynamicDelay = new BooleanSetting(EncryptedString.of("Dynamic Delay"), true)
      .setDescription(EncryptedString.of("Adds random timing variations to avoid detection"));
   private static final int MAIN_INVENTORY_FIRST = 9;
   private static final int MAIN_INVENTORY_LAST = 35;
   private int clock;
   private boolean safeMode;
   private int lastHoveredIndex = -1;
   private boolean swappedThisSlot;

   public HoverTotem() {
      super(
         EncryptedString.of("Autototem - legit"),
         EncryptedString.of("Equips totems when hovered - optimized and perfected with DhandMod module"),
         -1,
         Category.CRYSTAL
      );
      this.addSettings(new Setting[]{this.delay, this.hotbar, this.slot, this.dynamicDelay});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(PlayerTickEndListener.class, this);
      this.clock = 0;
      this.safeMode = false;
      this.lastHoveredIndex = -1;
      this.swappedThisSlot = false;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PlayerTickEndListener.class, this);
      super.onDisable();
   }

   @Override
   public void onPlayerTickEnd() {
      if (this.mc.currentScreen instanceof InventoryScreen inv) {
         if (((PlayerScreenHandler)inv.getScreenHandler()).getCursorStack().isEmpty()) {
            boolean offhandTotem = this.mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
            int hotbarSlotIndex = this.slot.getValueInt() - 1;
            boolean hotbarTotem = this.mc.player.getInventory().getStack(hotbarSlotIndex).isOf(Items.TOTEM_OF_UNDYING);
            this.safeMode = offhandTotem && hotbarTotem;
            Slot hoveredSlot = ((HandledScreenMixin)inv).getFocusedSlot();
            int index = hoveredSlot == null ? -1 : hoveredSlot.getIndex();
            if (index >= 9 && index <= 35) {
               if (index != this.lastHoveredIndex) {
                  this.lastHoveredIndex = index;
                  this.swappedThisSlot = false;
                  this.clock = this.delay.getValueInt();
               }

               if (hoveredSlot.getStack().getItem() == Items.TOTEM_OF_UNDYING) {
                  if (!this.swappedThisSlot) {
                     if (this.clock > 0) {
                        this.clock--;
                     } else {
                        if (this.executeTotemSwap(inv, index)) {
                           this.swappedThisSlot = true;
                           this.clock = this.getDynamicDelay();
                        }
                     }
                  }
               }
            } else {
               this.lastHoveredIndex = -1;
               this.swappedThisSlot = false;
            }
         }
      } else {
         this.clock = this.delay.getValueInt();
         this.safeMode = false;
         this.lastHoveredIndex = -1;
      }
   }

   private int getDynamicDelay() {
      int base = this.delay.getValueInt();
      if (this.safeMode) {
         base++;
      }

      return this.dynamicDelay.getValue() ? Math.max(0, base + ThreadLocalRandom.current().nextInt(-2, 3)) : base;
   }

   private void performSwap(InventoryScreen inv, int from, int to) {
      this.mc.interactionManager.clickSlot(((PlayerScreenHandler)inv.getScreenHandler()).syncId, from, to, SlotActionType.SWAP, this.mc.player);
   }

   private boolean executeTotemSwap(InventoryScreen inv, int from) {
      int hotbarSlot = this.slot.getValueInt() - 1;
      if (!this.mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
         this.performSwap(inv, from, 40);
         return true;
      } else if (this.hotbar.getValue() && this.mc.player.getInventory().getStack(hotbarSlot).getItem() != Items.TOTEM_OF_UNDYING && from != hotbarSlot) {
         this.performSwap(inv, from, hotbarSlot);
         return true;
      } else {
         return false;
      }
   }
}
