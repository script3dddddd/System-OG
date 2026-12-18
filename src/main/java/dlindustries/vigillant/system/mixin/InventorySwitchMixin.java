package dlindustries.vigillant.system.mixin;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.module.modules.crystal.DhandMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MinecraftClient.class})
public class InventorySwitchMixin {
   @Inject(
      method = {"handleInputEvents"},
      at = {@At("HEAD")}
   )
   private void onInventoryKeyPress(CallbackInfo ci) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player != null && client.currentScreen == null) {
         DhandMod module = system.INSTANCE.getModuleManager().getModule(DhandMod.class);
         if (module != null && module.isEnabled()) {
            if (client.interactionManager == null || !client.interactionManager.hasRidingInventory()) {
               KeyBinding inventoryKey = client.options.inventoryKey;
               if (inventoryKey.wasPressed()) {
                  if (DhandMod.handleInventoryKey()) {
                     inventoryKey.setPressed(false);
                  }
               }
            }
         }
      }
   }

   @Inject(
      method = {"handleInputEvents"},
      at = {@At("TAIL")}
   )
   private void openDhandInventory(CallbackInfo ci) {
      DhandMod.openInventoryIfPending();
   }
}
