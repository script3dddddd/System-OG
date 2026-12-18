package dlindustries.vigillant.system.gui;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.modules.client.ClickGUI;
import dlindustries.vigillant.system.utils.ColorUtils;
import dlindustries.vigillant.system.utils.RenderUtils;
import dlindustries.vigillant.system.utils.TextRenderer;
import dlindustries.vigillant.system.utils.Utils;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ClickGui extends Screen {
   public List<Window> windows = new ArrayList<>();
   public Color currentColor;
   private static final Identifier BACKGROUND_IMAGE = Identifier.of("system", "images/background-army.png");

   public ClickGui() {
      super(Text.empty());
      int offsetX = 50;

      for(Category category : Category.values()) {
         this.windows.add(new Window(offsetX, 50, 230, 30, category, this));
         offsetX += 250;
      }

   }

   public boolean isDraggingAlready() {
      for(Window window : this.windows) {
         if (window.dragging) {
            return true;
         }
      }

      return false;
   }

   private void renderPlayerName(DrawContext context) {
      if (system.mc.player != null && system.mc.getWindow() != null) {
         RenderUtils.scaledProjection();
         String playerName = system.mc.player.getName().getString();
         String playerText = "Player | " + playerName;
         String systemText = "Credits: Deepseek R1, lvstrng, DL-industries";
         int screenWidth = system.mc.getWindow().getScaledWidth();
         int screenHeight = system.mc.getWindow().getScaledHeight();
         int textWidthPlayer = TextRenderer.getWidth(playerText);
         int textWidthSystem = TextRenderer.getWidth(systemText);
         int textHeight = 9;
         float scale = 0.5F;
         int scaledTextWidthPlayer = Math.round((float)textWidthPlayer * scale);
         int scaledTextHeight = Math.round((float)textHeight * scale);
         int scaledTextWidthSystem = Math.round((float)textWidthSystem * scale);
         int padding = 3;
         int xPlayer = screenWidth - scaledTextWidthPlayer - padding;
         int yPlayer = screenHeight - scaledTextHeight - padding;
         int ySystem = screenHeight - scaledTextHeight - padding;
         context.getMatrices().push();
         context.getMatrices().translate((float)xPlayer, (float)yPlayer, 0.0F);
         context.getMatrices().scale(scale, scale, 1.0F);
         RenderUtils.renderRoundedQuad(context.getMatrices(), new Color(20, 20, 20, 150), (double)-2.0F, (double)-1.0F, (double)(scaledTextWidthPlayer + 4), (double)(scaledTextHeight + 2), (double)2.0F, (double)3.0F);
         TextRenderer.drawString(playerText, context, 0, 0, Utils.getMainColor(255, 0).getRGB());
         context.getMatrices().pop();
         context.getMatrices().push();
         context.getMatrices().translate((float)padding, (float)ySystem, 0.0F);
         context.getMatrices().scale(scale, scale, 1.0F);
         RenderUtils.renderRoundedQuad(context.getMatrices(), new Color(20, 20, 20, 150), (double)-2.0F, (double)-1.0F, (double)(scaledTextWidthSystem + 4), (double)(scaledTextHeight + 2), (double)2.0F, (double)3.0F);
         TextRenderer.drawString(systemText, context, 0, 0, Utils.getMainColor(255, 0).getRGB());
         context.getMatrices().pop();
         RenderUtils.unscaledProjection();
      }
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      if (system.mc.currentScreen == this) {
         if (system.INSTANCE.previousScreen != null) {
            system.INSTANCE.previousScreen.render(context, 0, 0, delta);
         }

         if (this.currentColor == null) {
            this.currentColor = new Color(0, 0, 0, 0);
         } else {
            this.currentColor = new Color(0, 0, 0, this.currentColor.getAlpha());
         }

         if (this.currentColor.getAlpha() != (ClickGUI.background.getValue() ? 200 : 0)) {
            this.currentColor = ColorUtils.smoothAlphaTransition(0.05F, ClickGUI.background.getValue() ? 200 : 0, this.currentColor);
         }

         if (system.mc.currentScreen instanceof ClickGui) {
            context.fill(0, 0, system.mc.getWindow().getWidth(), system.mc.getWindow().getHeight(), this.currentColor.getRGB());
         }

         if (ClickGUI.backgroundImage.getValue()) {
            RenderUtils.unscaledProjection();
            int imageWidth = 699;
            int imageHeight = 357;
            int screenWidth = system.mc.getWindow().getWidth();
            int screenHeight = system.mc.getWindow().getHeight();
            int imageX = (screenWidth - imageWidth) / 2;
            int imageY = screenHeight - imageHeight;
            context.drawTexture(BACKGROUND_IMAGE, imageX, imageY, 0.0F, 0.0F, imageWidth, imageHeight, imageWidth, imageHeight);
            RenderUtils.scaledProjection();
         }

         RenderUtils.unscaledProjection();
         mouseX *= (int)MinecraftClient.getInstance().getWindow().getScaleFactor();
         mouseY *= (int)MinecraftClient.getInstance().getWindow().getScaleFactor();
         super.render(context, mouseX, mouseY, delta);

         for(Window window : this.windows) {
            window.render(context, mouseX, mouseY, delta);
            window.updatePosition((double)mouseX, (double)mouseY, delta);
         }

         this.renderPlayerName(context);
         RenderUtils.scaledProjection();
      }

   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      for(Window window : this.windows) {
         window.keyPressed(keyCode, scanCode, modifiers);
      }

      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      mouseX *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());
      mouseY *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());

      for(Window window : this.windows) {
         window.mouseClicked(mouseX, mouseY, button);
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      mouseX *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());
      mouseY *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());

      for(Window window : this.windows) {
         window.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
      }

      return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      mouseY *= MinecraftClient.getInstance().getWindow().getScaleFactor();

      for(Window window : this.windows) {
         window.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      ((ClickGUI)system.INSTANCE.getModuleManager().getModule(ClickGUI.class)).setEnabledStatus(false);
      this.onGuiClose();
   }

   public void onGuiClose() {
      system.mc.setScreenAndRender(system.INSTANCE.previousScreen);
      this.currentColor = null;

      for(Window window : this.windows) {
         window.onGuiClose();
      }

   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      mouseX *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());
      mouseY *= (double)((int)MinecraftClient.getInstance().getWindow().getScaleFactor());

      for(Window window : this.windows) {
         window.mouseReleased(mouseX, mouseY, button);
      }

      return super.mouseReleased(mouseX, mouseY, button);
   }
}
