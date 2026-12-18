package dlindustries.vigillant.system.module.modules.render;

import dlindustries.vigillant.system.event.events.HudListener;
import dlindustries.vigillant.system.event.events.PacketSendListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.MathUtils;
import dlindustries.vigillant.system.utils.RenderUtils;
import dlindustries.vigillant.system.utils.TextRenderer;
import java.awt.Color;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class TargetHud extends Module implements HudListener, PacketSendListener {
   private final NumberSetting xCoord = new NumberSetting(EncryptedString.of("X"), 0.0, 1920.0, 500.0, 1.0);
   private final NumberSetting yCoord = new NumberSetting(EncryptedString.of("Y"), 0.0, 1080.0, 500.0, 1.0);
   private final BooleanSetting hudTimeout = new BooleanSetting(EncryptedString.of("Timeout"), true)
      .setDescription(EncryptedString.of("Target hud will disappear after 10 seconds"));
   private static final Color PANEL_COLOR = new Color(10, 10, 20, 220);
   private static final Color MAIN_COLOR = new Color(102, 0, 255, 255);
   private static final Color GLOW_COLOR = new Color(64, 0, 255, 100);
   private static final Color ACCENT_COLOR = new Color(7, 0, 200, 255);
   private static final int PANEL_WIDTH = 340;
   private static final int PANEL_HEIGHT = 200;
   private static final int BORDER_RADIUS = 8;
   private long lastAttackTime = 0L;
   public static float animation;
   private static final long timeout = 10000L;

   public TargetHud() {
      super(EncryptedString.of("Target HUD"), EncryptedString.of("Gives you information about the enemy player"), -1, Category.RENDER);
      this.addSettings(new Setting[]{this.xCoord, this.yCoord, this.hudTimeout});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(PacketSendListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(PacketSendListener.class, this);
      super.onDisable();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      DrawContext context = event.context;
      int x = this.xCoord.getValueInt();
      int y = this.yCoord.getValueInt();
      RenderUtils.unscaledProjection();
      if ((!this.hudTimeout.getValue() || System.currentTimeMillis() - this.lastAttackTime <= 10000L)
         && this.mc.player.getAttacking() != null
         && this.mc.player.getAttacking() instanceof PlayerEntity player
         && player.isAlive()) {
         float var10000;
         byte var10001;
         label58: {
            var10000 = animation;
            if (this.mc.player.getAttacking() instanceof PlayerEntity player1 && player1.isAlive()) {
               var10001 = 0;
               break label58;
            }

            var10001 = 1;
         }

         animation = RenderUtils.fast(var10000, (float)var10001, 15.0F);
         PlayerListEntry entry = this.mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
         float tx = (float)x;
         float ty = (float)y;
         MatrixStack matrixStack = context.getMatrices();
         float thetaRotation = 90.0F * animation;
         matrixStack.push();
         matrixStack.translate(tx, ty, 0.0F);
         matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(thetaRotation));
         matrixStack.translate(-tx, -ty, 0.0F);
         RenderUtils.renderRoundedQuad(matrixStack, PANEL_COLOR, (double)x, (double)y, (double)(x + 340), (double)(y + 200), 8.0, 8.0, 8.0, 8.0, 10.0);

         for (int i = 0; i < 3; i++) {
            RenderUtils.renderRoundedOutline(
               context, GLOW_COLOR, (double)(x - i), (double)(y - i), (double)(x + 340 + i), (double)(y + 200 + i), 8.0, 8.0, 8.0, 8.0, 1.0, 10.0
            );
         }

         RenderUtils.renderRoundedOutline(context, MAIN_COLOR, (double)x, (double)y, (double)(x + 340), (double)(y + 200), 8.0, 8.0, 8.0, 8.0, 1.0, 10.0);
         RenderUtils.renderRoundedQuad(matrixStack, MAIN_COLOR, (double)x, (double)(y + 27), (double)(x + 340), (double)(y + 29), 0.0, 0.0, 0.0, 0.0, 10.0);
         TextRenderer.drawString(
            player.getName().getString() + " §8| §b" + MathUtils.roundToDecimal((double)player.distanceTo(this.mc.player), 0.5) + " blocks",
            context,
            x + 28,
            y + 8,
            Color.WHITE.getRGB()
         );
         if (entry != null) {
            PlayerSkinDrawer.draw(context, entry.getSkinTextures().texture(), x + 5, y + 5, 20);
         }

         int infoY = y + 35;
         int lineHeight = 25;
         TextRenderer.drawString("§7Type: " + (entry == null ? "§cBot" : "§aPlayer"), context, x + 5, infoY, Color.WHITE.getRGB());
         infoY += lineHeight;
         float health = player.getHealth() + player.getAbsorptionAmount();
         TextRenderer.drawString("§7Health: §a" + String.format("%.1f❤", health), context, x + 5, infoY, Color.WHITE.getRGB());
         infoY += lineHeight;
         TextRenderer.drawString("§7Invisible: " + (player.isInvisible() ? "§cYes" : "§aNo"), context, x + 5, infoY, Color.WHITE.getRGB());
         infoY += lineHeight;
         if (entry != null) {
            int ping = entry.getLatency();
            Color pingColor = ping < 100 ? Color.GREEN : (ping < 200 ? Color.YELLOW : Color.RED);
            TextRenderer.drawString("§7Ping: " + ping + "ms", context, x + 5, infoY, pingColor.getRGB());
            infoY += lineHeight;
         }

         int healthHeight = Math.min(Math.round(health * 5.0F), 171);
         int barX = x + 340 - 8;
         context.fill(barX, y + 200, barX + 4, y + 200 - 171, new Color(30, 30, 40, 200).getRGB());
         context.fill(barX, y + 200, barX + 4, y + 200 - healthHeight, this.getHealthColor(health).getRGB());
         RenderUtils.renderRoundedOutline(
            context, GLOW_COLOR, (double)(barX - 1), (double)(y + 200 - healthHeight - 1), (double)(barX + 5), (double)(y + 201), 0.0, 0.0, 0.0, 0.0, 1.0, 10.0
         );
         if (player.hurtTime != 0) {
            TextRenderer.drawString("§7Damage Tick: " + player.hurtTime, context, x + 125, y + 35, Color.WHITE.getRGB());
            context.fill(x + 125, y + 55, x + 125 + player.hurtTime * 15, y + 58, this.getDamageTickColor(player.hurtTime).getRGB());
            RenderUtils.renderRoundedOutline(
               context,
               GLOW_COLOR,
               (double)(x + 124),
               (double)(y + 54),
               (double)(x + 125 + player.hurtTime * 15 + 1),
               (double)(y + 59),
               0.0,
               0.0,
               0.0,
               0.0,
               1.0,
               10.0
            );
         }

         matrixStack.pop();
      } else {
         animation = RenderUtils.fast(animation, 1.0F, 15.0F);
      }

      RenderUtils.scaledProjection();
   }

   private Color getHealthColor(float health) {
      if (health > 15.0F) {
         return new Color(0, 255, 0);
      } else if (health > 10.0F) {
         return new Color(255, 255, 0);
      } else {
         return health > 5.0F ? new Color(255, 165, 0) : new Color(255, 0, 0);
      }
   }

   private Color getDamageTickColor(int hurtTime) {
      float progress = (float)hurtTime / 10.0F;
      return new Color((int)(255.0F * (1.0F - progress)), (int)(255.0F * progress), 0);
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof PlayerInteractEntityC2SPacket packet) {
         packet.handle(new Handler() {
            public void interact(Hand hand) {
            }

            public void interactAt(Hand hand, Vec3d pos) {
            }

            public void attack() {
               if (TargetHud.this.mc.targetedEntity instanceof PlayerEntity) {
                  TargetHud.this.lastAttackTime = System.currentTimeMillis();
               }
            }
         });
      }
   }
}
