package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.event.events.GameRenderListener;
import dlindustries.vigillant.system.event.events.PlayerTickEndListener;
import dlindustries.vigillant.system.event.events.PlayerTickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.ModeSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.FakeInvScreen;
import dlindustries.vigillant.system.utils.InventoryUtils;
import dlindustries.vigillant.system.utils.TimerUtils;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoInventoryTotem extends Module implements PlayerTickListener, PlayerTickEndListener, GameRenderListener {
   private final ModeSetting<AutoInventoryTotem.Mode> mode = new ModeSetting<>(
         EncryptedString.of("Mode"), AutoInventoryTotem.Mode.Blatant, AutoInventoryTotem.Mode.class
      )
      .setDescription(EncryptedString.of("Whether to randomize the toteming pattern or no"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 20.0, 1.0, 0.1)
      .setDescription(
         EncryptedString.of(
            "Ticks to wait before swapping. Default 1 (50 ms); fractions are allowed (0.1 = 5 ms). The swap never happens before the inventory has rendered once"
         )
      );
   private final BooleanSetting hotbar = new BooleanSetting(EncryptedString.of("Hotbar"), true)
      .setDescription(EncryptedString.of("Puts a totem in your hotbar as well, if enabled (Setting below will work if this is enabled)"));
   private final NumberSetting totemSlot = new NumberSetting(EncryptedString.of("Totem Slot"), 1.0, 9.0, 9.0, 1.0)
      .setDescription(EncryptedString.of("Your preferred totem slot"));
   private final BooleanSetting autoSwitch = new BooleanSetting(EncryptedString.of("Auto Switch"), false)
      .setDescription(EncryptedString.of("Switches to totem slot when going inside the inventory"));
   private final BooleanSetting forceTotem = new BooleanSetting(EncryptedString.of("Force Totem"), false)
      .setDescription(EncryptedString.of("Puts the totem in the slot, regardless if its space is taken up by something else"));
   private final BooleanSetting autoOpen = new BooleanSetting(EncryptedString.of("Auto Open"), false)
      .setDescription(EncryptedString.of("Automatically opens and closes the inventory for you"));
   private final NumberSetting stayOpenFor = new NumberSetting(EncryptedString.of("Stay Open For"), 0.0, 20.0, 0.0, 1.0);
   private final TimerUtils openTimer = new TimerUtils();
   private boolean screenTracked;
   private int renderedFrames;
   private int lastActionAge = -1;
   private int closeClock = -1;

   public AutoInventoryTotem() {
      super(
         EncryptedString.of("Autototem-blatant"),
         EncryptedString.of("Automatically equips a totem in your offhand and main hand if empty"),
         -1,
         Category.CRYSTAL
      );
      this.addSettings(new Setting[]{this.mode, this.delay, this.hotbar, this.totemSlot, this.autoSwitch, this.forceTotem, this.autoOpen, this.stayOpenFor});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(PlayerTickListener.class, this);
      this.eventManager.add(PlayerTickEndListener.class, this);
      this.eventManager.add(GameRenderListener.class, this);
      this.resetScreenState();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PlayerTickListener.class, this);
      this.eventManager.remove(PlayerTickEndListener.class, this);
      this.eventManager.remove(GameRenderListener.class, this);
      this.resetScreenState();
      super.onDisable();
   }

   @Override
   public void onPlayerTick() {
      if (this.shouldOpenScreen() && this.autoOpen.getValue()) {
         this.mc.setScreen(new FakeInvScreen(this.mc.player));
      }
   }

   @Override
   public void onPlayerTickEnd() {
      if (!this.isInventoryOpen()) {
         this.resetScreenState();
      } else {
         this.trackScreen();
         if (this.autoSwitch.getValue()) {
            this.mc.player.getInventory().selectedSlot = this.totemSlot.getValueInt() - 1;
         }

         if (this.actionDelayElapsed() && this.shouldCloseScreen() && this.autoOpen.getValue()) {
            if (this.closeClock != 0) {
               this.closeClock--;
               return;
            }

            this.mc.currentScreen.close();
            this.resetScreenState();
         }
      }
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent event) {
      if (this.isInventoryOpen()) {
         if (this.mc.player != null && this.mc.interactionManager != null) {
            this.trackScreen();
            this.renderedFrames++;
            if (this.renderedFrames >= 2) {
               if (this.actionDelayElapsed()) {
                  if (this.lastActionAge != this.mc.player.age) {
                     this.lastActionAge = this.mc.player.age;
                     this.swapTotem();
                  }
               }
            }
         }
      }
   }

   private void swapTotem() {
      PlayerInventory inventory = this.mc.player.getInventory();
      int syncId = ((PlayerScreenHandler)((InventoryScreen)this.mc.currentScreen).getScreenHandler()).syncId;
      if (((ItemStack)inventory.offHand.get(0)).getItem() != Items.TOTEM_OF_UNDYING) {
         int slot = this.findTotemSlot();
         if (slot != -1) {
            this.mc.interactionManager.clickSlot(syncId, slot, 40, SlotActionType.SWAP, this.mc.player);
            return;
         }
      }

      if (this.hotbar.getValue()) {
         ItemStack mainHand = this.mc.player.getMainHandStack();
         if (mainHand.isEmpty() || this.forceTotem.getValue() && mainHand.getItem() != Items.TOTEM_OF_UNDYING) {
            int slot = this.findTotemSlot();
            if (slot != -1) {
               this.mc.interactionManager.clickSlot(syncId, slot, inventory.selectedSlot, SlotActionType.SWAP, this.mc.player);
            }
         }
      }
   }

   private int findTotemSlot() {
      return this.mode.isMode(AutoInventoryTotem.Mode.Blatant) ? InventoryUtils.findTotemSlot() : InventoryUtils.findRandomTotemSlot();
   }

   private void trackScreen() {
      if (!this.screenTracked) {
         this.screenTracked = true;
         this.openTimer.reset();
         this.renderedFrames = 0;
         this.lastActionAge = -1;
         this.closeClock = this.stayOpenFor.getValueInt();
      }
   }

   private void resetScreenState() {
      this.screenTracked = false;
      this.renderedFrames = 0;
      this.lastActionAge = -1;
      this.closeClock = -1;
   }

   private boolean actionDelayElapsed() {
      return this.openTimer.hasReached(this.delay.getValue() * 50.0);
   }

   private boolean isInventoryOpen() {
      return this.mc.currentScreen instanceof InventoryScreen;
   }

   public boolean shouldCloseScreen() {
      return this.hotbar.getValue()
         ? this.mc.player.getInventory().getStack(this.totemSlot.getValueInt() - 1).getItem() == Items.TOTEM_OF_UNDYING
            && this.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING
            && this.mc.currentScreen instanceof FakeInvScreen
         : this.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING && this.mc.currentScreen instanceof FakeInvScreen;
   }

   public boolean shouldOpenScreen() {
      return this.hotbar.getValue()
         ? (
               this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
                  || this.mc.player.getInventory().getStack(this.totemSlot.getValueInt() - 1).getItem() != Items.TOTEM_OF_UNDYING
            )
            && !(this.mc.currentScreen instanceof FakeInvScreen)
            && InventoryUtils.countItemExceptHotbar(item -> item == Items.TOTEM_OF_UNDYING) != 0
         : this.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
            && !(this.mc.currentScreen instanceof FakeInvScreen)
            && InventoryUtils.countItemExceptHotbar(item -> item == Items.TOTEM_OF_UNDYING) != 0;
   }

   public static enum Mode {
      Blatant,
      Random;
   }
}
