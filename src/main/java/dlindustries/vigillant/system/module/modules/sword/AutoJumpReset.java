package dlindustries.vigillant.system.module.modules.sword;

import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.MathUtils;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;

public final class AutoJumpReset extends Module implements TickListener {
   private final NumberSetting chance = new NumberSetting(EncryptedString.of("Chance"), 0.0, 100.0, 100.0, 1.0);
   private final BooleanSetting requireForward = new BooleanSetting(EncryptedString.of("Require holding W"), true);
   private boolean releaseJumpNextTick;

   public AutoJumpReset() {
      super(
         EncryptedString.of("Jump Reset"), EncryptedString.of("Sword pvp technique to take less knockback - Do not enable for Crystal pvp"), -1, Category.sword
      );
      this.addSettings(new Setting[]{this.chance, this.requireForward});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.releaseJumpNextTick = false;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      if (this.releaseJumpNextTick) {
         this.releaseJumpKey();
         this.releaseJumpNextTick = false;
      }

      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.player != null) {
         if (this.releaseJumpNextTick) {
            this.releaseJumpKey();
            this.releaseJumpNextTick = false;
         }

         if (this.mc.currentScreen == null) {
            if (!this.mc.player.isUsingItem()) {
               if (this.mc.player.hurtTime != 0) {
                  if (this.mc.player.isOnGround()) {
                     if (!this.requireForward.getValue() || this.mc.options.forwardKey.isPressed()) {
                        if (this.mc.player.hurtTime == this.mc.player.maxHurtTime - 1) {
                           if (MathUtils.randomInt(1, 100) <= this.chance.getValueInt()) {
                              this.pressJumpKey();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void pressJumpKey() {
      KeyBinding binding = this.mc.options.jumpKey;
      if (binding.isUnbound()) {
         this.mc.player.jump();
      } else {
         Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         KeyBinding.setKeyPressed(key, true);
         this.releaseJumpNextTick = true;
      }
   }

   private void releaseJumpKey() {
      KeyBinding binding = this.mc.options.jumpKey;
      if (!binding.isUnbound()) {
         Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         KeyBinding.setKeyPressed(key, false);
      }
   }
}
