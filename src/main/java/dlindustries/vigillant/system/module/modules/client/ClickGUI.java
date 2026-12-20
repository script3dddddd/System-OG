package dlindustries.vigillant.system.module.modules.client;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.event.events.PacketReceiveListener;
import dlindustries.vigillant.system.gui.ClickGui;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.ModeSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import org.lwjgl.glfw.GLFW;

public final class ClickGUI extends Module implements PacketReceiveListener {
   public static final NumberSetting red = new NumberSetting(EncryptedString.of("Red"), (double)0.0F, (double)255.0F, (double)10.0F, (double)1.0F);
   public static final NumberSetting green = new NumberSetting(EncryptedString.of("Green"), (double)0.0F, (double)255.0F, (double)10.0F, (double)1.0F);
   public static final NumberSetting blue = new NumberSetting(EncryptedString.of("Blue"), (double)0.0F, (double)255.0F, (double)50.0F, (double)1.0F);
   public static final NumberSetting alphaWindow = new NumberSetting(EncryptedString.of("Window Alpha"), (double)0.0F, (double)255.0F, (double)180.0F, (double)1.0F);
   public static final BooleanSetting breathing = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Breathing"), true)).setDescription(EncryptedString.of("System breathing theme"));
   public static final BooleanSetting background = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Background"), true)).setDescription(EncryptedString.of("Renders the background of the Click Gui"));
   public static final BooleanSetting backgroundImage = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Background Image"), false)).setDescription(EncryptedString.of("Show the background image in ClickGUI"));
   public static final BooleanSetting customFont = new BooleanSetting(EncryptedString.of("Custom Font"), true);
   private final BooleanSetting preventClose = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Prevent Close"), true)).setDescription(EncryptedString.of("For servers with freeze plugins"));
   public static final NumberSetting roundQuads = new NumberSetting(EncryptedString.of("Roundness"), (double)1.0F, (double)10.0F, (double)5.0F, (double)1.0F);
   public static final ModeSetting<ClickGUI.AnimationMode> animationMode;
   public static final BooleanSetting antiAliasing;

   public ClickGUI() {
      super(EncryptedString.of("System"), EncryptedString.of("Client developed by DL-industries"), GLFW.GLFW_KEY_INSERT, Category.CLIENT);
      red.setValue((double)10.0F);
      green.setValue((double)10.0F);
      blue.setValue((double)50.0F);
      this.addSettings(new Setting[]{alphaWindow, breathing, background, backgroundImage, this.preventClose, roundQuads, animationMode, antiAliasing, customFont});
   }

   public void onEnable() {
      this.eventManager.add(PacketReceiveListener.class, this);
      system.INSTANCE.previousScreen = this.mc.currentScreen;
      if (system.INSTANCE.clickGui != null) {
         this.mc.setScreenAndRender(system.INSTANCE.clickGui);
      } else if (this.mc.currentScreen instanceof InventoryScreen) {
         system.INSTANCE.guiInitialized = true;
      }

      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(PacketReceiveListener.class, this);
      if (this.mc.currentScreen instanceof ClickGui) {
         system.INSTANCE.clickGui.close();
         this.mc.setScreenAndRender(system.INSTANCE.previousScreen);
         system.INSTANCE.clickGui.onGuiClose();
      } else if (this.mc.currentScreen instanceof InventoryScreen) {
         system.INSTANCE.guiInitialized = false;
      }

      super.onDisable();
   }

   public void onPacketReceive(PacketReceiveListener.PacketReceiveEvent event) {
      if (system.INSTANCE.guiInitialized && event.packet instanceof OpenScreenS2CPacket && this.preventClose.getValue()) {
         event.cancel();
      }

   }

   private static int interpolateColor(int start, int end, float progress) {
      return (int)((float)start + (float)(end - start) * progress);
   }

   static {
      animationMode = new ModeSetting<>(EncryptedString.of("Animations"), ClickGUI.AnimationMode.Normal, AnimationMode.class);
      antiAliasing = (BooleanSetting)(new BooleanSetting(EncryptedString.of("MSAA"), true)).setDescription(EncryptedString.of("Anti Aliasing | Smoother UI edges |"));
   }

   public static enum AnimationMode {
      Normal,
      Positive,
      Off;
   }
}
