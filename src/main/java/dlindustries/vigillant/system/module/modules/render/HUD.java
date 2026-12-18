package dlindustries.vigillant.system.module.modules.render;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.event.events.HudListener;
import dlindustries.vigillant.system.gui.ClickGui;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.modules.client.ClickGUI;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.RenderUtils;
import dlindustries.vigillant.system.utils.TextRenderer;
import dlindustries.vigillant.system.utils.Utils;
import java.awt.Color;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class HUD extends Module implements HudListener {
   private static final CharSequence system = EncryptedString.of("System |");
   private final BooleanSetting info = new BooleanSetting(EncryptedString.of("Info"), true);
   private final BooleanSetting modules = new BooleanSetting("Modules", false).setDescription(EncryptedString.of("Renders module array list"));

   public HUD() {
      super(EncryptedString.of("HUD"), EncryptedString.of("Overlay the system as you play"), -1, Category.RENDER);
      this.addSettings(new Setting[]{this.info, this.modules});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      if (this.mc.currentScreen != dlindustries.vigillant.system.system.INSTANCE.clickGui) {
         DrawContext context = event.context;
         boolean customFont = ClickGUI.customFont.getValue();
         if (!(this.mc.currentScreen instanceof ClickGui)) {
            if (this.info.getValue() && this.mc.player != null) {
               RenderUtils.unscaledProjection();
               Identifier hudIconId = Identifier.of("system", "images/cat.png");
               int iconSize = 60;
               int iconX = 10;
               int iconY = 10;
               int cornerRadius = 8;
               int cornerSegments = 15;
               String playerName = this.mc.player.getName().getString();
               String serverName = this.mc.getCurrentServerEntry() == null ? "None" : this.mc.getCurrentServerEntry().address;
               String buildString = "System";
               String hudText = String.format("%s | %s | %s", buildString, playerName, serverName);
               int textX = iconX + iconSize + 10;
               int textY = iconY + (iconSize - 9) / 2;
               int bgPaddingX = 10;
               int bgPaddingY = 10;
               int textWidth = TextRenderer.getWidth(hudText);
               RenderUtils.renderRoundedQuad(
                  context.getMatrices(),
                  new Color(35, 35, 35, 180),
                  (double)(iconX - bgPaddingX),
                  (double)(iconY - bgPaddingY),
                  (double)(textX + textWidth + bgPaddingX),
                  (double)(iconY + iconSize + bgPaddingY),
                  5.0,
                  15.0
               );
               context.drawTexture(hudIconId, iconX, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
               TextRenderer.drawString(hudText, context, textX, textY, Utils.getMainColor(255, 4).getRGB());
               RenderUtils.scaledProjection();
            }

            if (this.modules.getValue()) {
               int offset = 120;
               List<Module> enabledModules = dlindustries.vigillant.system.system.INSTANCE
                  .getModuleManager()
                  .getEnabledModules()
                  .stream()
                  .sorted((m1, m2) -> Integer.compare(TextRenderer.getWidth(m2.getName()), TextRenderer.getWidth(m1.getName())))
                  .toList();

               for (Module module : enabledModules) {
                  RenderUtils.unscaledProjection();
                  int charOffset = 6 + TextRenderer.getWidth(module.getName());
                  RenderUtils.renderRoundedQuad(
                     context.getMatrices(),
                     new Color(0, 0, 0, 175),
                     0.0,
                     (double)(offset - 4),
                     (double)(charOffset + 5),
                     (double)(offset + 9 * 2 - 1),
                     0.0,
                     0.0
                  );
                  context.fillGradient(
                     0,
                     offset - 4,
                     2,
                     offset + 9 * 2,
                     Utils.getMainColor(255, enabledModules.indexOf(module)).getRGB(),
                     Utils.getMainColor(255, enabledModules.indexOf(module) + 1).getRGB()
                  );
                  int charOffset2 = customFont ? 5 : 8;
                  TextRenderer.drawString(
                     module.getName(), context, charOffset2, offset + (customFont ? 1 : 0), Utils.getMainColor(255, enabledModules.indexOf(module)).getRGB()
                  );
                  offset += 9 * 2 + 3;
                  RenderUtils.scaledProjection();
               }
            }
         }
      }
   }
}
