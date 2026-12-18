package dlindustries.vigillant.system.module.modules.optimizer;

import dlindustries.vigillant.system.event.events.AttackListener;
import dlindustries.vigillant.system.event.events.BlockBreakingListener;
import dlindustries.vigillant.system.event.events.ItemUseListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.BlockUtils;
import dlindustries.vigillant.system.utils.EncryptedString;
import net.minecraft.block.Blocks;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public final class Prevent extends Module implements ItemUseListener, AttackListener, BlockBreakingListener {
   private final BooleanSetting doubleGlowstone = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Double Glowstone"), false)).setDescription(EncryptedString.of("Makes it so you can't charge the anchor again if it's already charged"));
   private final BooleanSetting glowstoneMisplace = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Glowstone Misplace"), false)).setDescription(EncryptedString.of("Makes it so you can only right-click with glowstone only when aiming at an anchor"));
   private final BooleanSetting anchorOnAnchor = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Anchor on Anchor"), false)).setDescription(EncryptedString.of("Makes it so you can't place an anchor on/next to another anchor unless charged"));
   private final BooleanSetting obsidianOnObsidian = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Obsidian On Obsidian"), false)).setDescription(EncryptedString.of("Makes it so you can't place obsidian on/next to another glowstone"));
   private final BooleanSetting glowstoneOnGlowstone = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Glowstone On Glowstone"), false)).setDescription(EncryptedString.of("Makes it so you can't place obsidian on/next to another glowstone"));
   private final BooleanSetting obiPunch = (BooleanSetting)(new BooleanSetting(EncryptedString.of("Auto-crystal bypass"), true)).setDescription(EncryptedString.of("Removes multiactions flags and packet order flags from Grim up to 80%"));
   private final BooleanSetting echestClick = (BooleanSetting)(new BooleanSetting(EncryptedString.of("E-chest click"), true)).setDescription(EncryptedString.of("Makes it so you can't click on e-chests with PvP items"));

   public Prevent() {
      super(EncryptedString.of("Misclick Optimizer"), EncryptedString.of("Prevents you from certain actions in crystal pvp"), -1, Category.optimizer);
      this.addSettings(new Setting[]{this.doubleGlowstone, this.glowstoneMisplace, this.anchorOnAnchor, this.obsidianOnObsidian, this.glowstoneOnGlowstone, this.obiPunch, this.echestClick});
   }

   public void onEnable() {
      this.eventManager.add(BlockBreakingListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      super.onEnable();
   }

   public void onDisable() {
      this.eventManager.remove(BlockBreakingListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   public void onAttack(AttackListener.AttackEvent event) {
      HitResult var3 = this.mc.crosshairTarget;
      if (var3 instanceof BlockHitResult hit) {
         if (this.obiPunch.getValue() && this.mc.player.isHolding(Items.END_CRYSTAL)) {
            event.cancel();
         }
      }

   }

   public void onBlockBreaking(BlockBreakingListener.BlockBreakingEvent event) {
      HitResult var3 = this.mc.crosshairTarget;
      if (var3 instanceof BlockHitResult hit) {
         if (this.obiPunch.getValue() && this.mc.player.isHolding(Items.END_CRYSTAL)) {
            event.cancel();
         }
      }

   }

   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      HitResult var3 = this.mc.crosshairTarget;
      if (var3 instanceof BlockHitResult hit) {
         if (BlockUtils.isAnchorCharged(hit.getBlockPos()) && this.doubleGlowstone.getValue() && this.mc.player.isHolding(Items.GLOWSTONE)) {
            event.cancel();
         }

         if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.RESPAWN_ANCHOR) && this.glowstoneMisplace.getValue() && this.mc.player.isHolding(Items.GLOWSTONE)) {
            event.cancel();
         }

         if (BlockUtils.isAnchorNotCharged(hit.getBlockPos()) && this.anchorOnAnchor.getValue() && this.mc.player.isHolding(Items.RESPAWN_ANCHOR)) {
            event.cancel();
         }

         if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN) && this.obsidianOnObsidian.getValue() && this.mc.player.isHolding(Items.OBSIDIAN) && !this.isLeftShiftDown()) {
            event.cancel();
         }

         if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.GLOWSTONE) && this.glowstoneOnGlowstone.getValue() && this.mc.player.isHolding(Items.GLOWSTONE)) {
            event.cancel();
         }

         if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.ENDER_CHEST) && this.echestClick.getValue() && (this.mc.player.getMainHandStack().getItem() instanceof SwordItem || this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL || this.mc.player.getMainHandStack().getItem() == Items.OBSIDIAN || this.mc.player.getMainHandStack().getItem() == Items.RESPAWN_ANCHOR || this.mc.player.getMainHandStack().getItem() == Items.GLOWSTONE)) {
            event.cancel();
         }
      }

   }

   private boolean isLeftShiftDown() {
      return InputUtil.isKeyPressed(this.mc.getWindow().getHandle(), 340);
   }
}
