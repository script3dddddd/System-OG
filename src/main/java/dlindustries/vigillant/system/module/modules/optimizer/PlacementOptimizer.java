package dlindustries.vigillant.system.module.modules.optimizer;

import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;

public final class PlacementOptimizer extends Module implements TickListener {
   private final NumberSetting blockDelay = (NumberSetting)(new NumberSetting(EncryptedString.of("Block delay"), (double)0.0F, (double)5.0F, (double)3.0F, 0.1)).setDescription(EncryptedString.of("Default vanilla block placement delay is 5 ticks"));
   private final NumberSetting totemDelay = (NumberSetting)(new NumberSetting(EncryptedString.of("Totem delay"), (double)0.0F, (double)5.0F, (double)3.0F, 0.1)).setDescription(EncryptedString.of("Default vanilla item use delay is 5 ticks"));
   private final NumberSetting crystalDelay = (NumberSetting)(new NumberSetting(EncryptedString.of("Crystal delay"), (double)0.0F, (double)2.0F, (double)0.0F, (double)1.0F)).setDescription(EncryptedString.of("Default Vanilla crystal placement delay is 2 ticks"));

   public PlacementOptimizer() {
      super(EncryptedString.of("Placement Optimizer"), EncryptedString.of("Adjusts block/crystal placement delays"), -1, Category.optimizer);
      this.addSettings(new Setting[]{this.blockDelay, this.totemDelay, this.crystalDelay});
   }

   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   public void onTick() {
   }

   public int getBlockDelay() {
      return this.blockDelay.getValueInt();
   }

   public int getCrystalDelay() {
      return this.crystalDelay.getValueInt();
   }

   public int getItemDelay() {
      return this.totemDelay.getValueInt();
   }
}
