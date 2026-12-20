package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

public final class DhandMod extends Module {
   private final NumberSetting slotSetting = new NumberSetting(EncryptedString.of("Totem Slot"), (double)1.0F, (double)9.0F, (double)9.0F, (double)1.0F);
   private final NumberSetting delaySetting = (NumberSetting)(new NumberSetting(EncryptedString.of("Open Delay"), (double)0.0F, (double)20.0F, (double)0.0F, (double)1.0F)).setDescription(EncryptedString.of("Ticks to wait after the slot switch before the inventory opens. 0 = same tick, 1 = next tick, 2 = two ticks later"));
   private static boolean openPending;
   private static int delayTicks;

   public DhandMod() {
      super(EncryptedString.of("D Hand Mod"), EncryptedString.of("Advanced version of D-hand-Mod - pair with autototem legit and general use."), -1, Category.CRYSTAL);
      this.addSettings(new Setting[]{this.slotSetting, this.delaySetting});
   }

   public void onDisable() {
      openPending = false;
      delayTicks = 0;
      super.onDisable();
   }

   public static boolean handleInventoryKey() {
      DhandMod module = (DhandMod)system.INSTANCE.getModuleManager().getModule(DhandMod.class);
      if (module != null && module.isEnabled()) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null && client.currentScreen == null) {
            int totemSlot = module.slotSetting.getValueInt() - 1;
            if (client.player.getInventory().selectedSlot != totemSlot) {
               if (!module.simulateHotbarKey(client, totemSlot)) {
                  client.player.getInventory().selectedSlot = totemSlot;
               }

               delayTicks = module.delaySetting.getValueInt();
            } else {
               delayTicks = 0;
            }

            openPending = true;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void openInventoryIfPending() {
      if (openPending) {
         if (delayTicks > 0) {
            --delayTicks;
         } else {
            openPending = false;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && client.currentScreen == null) {
               DhandMod module = (DhandMod)system.INSTANCE.getModuleManager().getModule(DhandMod.class);
               if (module != null) {
                  int totemSlot = module.slotSetting.getValueInt() - 1;
                  if (client.player.getInventory().selectedSlot != totemSlot) {
                     client.player.getInventory().selectedSlot = totemSlot;
                  }

                  client.setScreen(new InventoryScreen(client.player));
               }
            }
         }
      }
   }

   private boolean simulateHotbarKey(MinecraftClient client, int slot) {
      KeyBinding binding = client.options.hotbarKeys[slot];
      if (binding.isUnbound()) {
         return false;
      } else {
         InputUtil.Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         KeyBinding.setKeyPressed(key, true);
         KeyBinding.onKeyPressed(key);
         KeyBinding.setKeyPressed(key, false);
         return true;
      }
   }
}
