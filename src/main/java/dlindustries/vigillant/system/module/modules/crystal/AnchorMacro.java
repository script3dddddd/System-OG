package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.event.events.ItemUseListener;
import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.BlockUtils;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.InventoryUtils;
import dlindustries.vigillant.system.utils.KeyUtils;
import dlindustries.vigillant.system.utils.MathUtils;
import dlindustries.vigillant.system.utils.MouseSimulation;
import dlindustries.vigillant.system.utils.WorldUtils;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class AnchorMacro extends Module implements TickListener, ItemUseListener {
   private final BooleanSetting whileUse = new BooleanSetting(EncryptedString.of("While Use"), false)
      .setDescription(EncryptedString.of("If it should trigger while eating/using shield"));
   private final BooleanSetting stopOnKill = new BooleanSetting(EncryptedString.of("Stop on Kill"), false)
      .setDescription(EncryptedString.of("Doesn't anchor if body nearby"));
   private final BooleanSetting clickSimulation = new BooleanSetting(EncryptedString.of("Click Simulation"), true)
      .setDescription(EncryptedString.of("Makes the CPS hud think you're legit"));
   private final NumberSetting switchDelay = new NumberSetting(EncryptedString.of("Switch Delay"), 0.0, 20.0, 1.0, 1.0);
   private final NumberSetting switchChance = new NumberSetting(EncryptedString.of("Switch Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting(EncryptedString.of("Place Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final NumberSetting glowstoneDelay = new NumberSetting(EncryptedString.of("Glowstone Delay"), 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting glowstoneChance = new NumberSetting(EncryptedString.of("Glowstone Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting explodeDelay = new NumberSetting(EncryptedString.of("Explode Delay"), 0.0, 20.0, 1.0, 1.0);
   private final NumberSetting explodeChance = new NumberSetting(EncryptedString.of("Explode Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting explodeSlot = new NumberSetting(EncryptedString.of("Explode Slot"), 1.0, 9.0, 9.0, 1.0);
   private final BooleanSetting onlyOwn = new BooleanSetting(EncryptedString.of("Only Own"), false);
   private final BooleanSetting onlyCharge = new BooleanSetting(EncryptedString.of("Only Charge"), false);
   private int switchClock = 0;
   private int glowstoneClock = 0;
   private int explodeClock = 0;
   private final Set<BlockPos> ownedAnchors = new HashSet<>();

   public AnchorMacro() {
      super(EncryptedString.of("Anchor Macro"), EncryptedString.of("Automatically blows up respawn anchors for you"), -1, Category.CRYSTAL);
      this.addSettings(
         new Setting[]{
            this.whileUse,
            this.stopOnKill,
            this.clickSimulation,
            this.placeChance,
            this.switchDelay,
            this.switchChance,
            this.glowstoneDelay,
            this.glowstoneChance,
            this.explodeDelay,
            this.explodeChance,
            this.explodeSlot,
            this.onlyOwn,
            this.onlyCharge
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.switchClock = 0;
      this.glowstoneClock = 0;
      this.explodeClock = 0;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.currentScreen == null) {
         if (this.whileUse.getValue()
            || !this.mc.player.isUsingItem()
               && !this.mc.player.getActiveItem().getItem().getComponents().contains(DataComponentTypes.FOOD)
               && !(this.mc.player.getActiveItem().getItem() instanceof ShieldItem)) {
            if (!this.stopOnKill.getValue() || !WorldUtils.isDeadBodyNearby()) {
               int randomInt = MathUtils.randomInt(1, 100);
               if (KeyUtils.isKeyPressed(1)
                  && this.mc.crosshairTarget instanceof BlockHitResult hit
                  && BlockUtils.isBlock(hit.getBlockPos(), Blocks.RESPAWN_ANCHOR)) {
                  if (this.onlyOwn.getValue() && !this.ownedAnchors.contains(hit.getBlockPos())) {
                     return;
                  }

                  this.mc.options.useKey.setPressed(false);
                  if (BlockUtils.isAnchorNotCharged(hit.getBlockPos())) {
                     randomInt = MathUtils.randomInt(1, 100);
                     if (randomInt <= this.placeChance.getValueInt()) {
                        if (!this.mc.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
                           if (this.switchClock != this.switchDelay.getValueInt()) {
                              this.switchClock++;
                              return;
                           }

                           randomInt = MathUtils.randomInt(1, 100);
                           if (randomInt <= this.switchChance.getValueInt()) {
                              this.switchClock = 0;
                              InventoryUtils.selectItemFromHotbar(Items.GLOWSTONE);
                           }
                        }

                        if (this.mc.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
                           if (this.glowstoneClock != this.glowstoneDelay.getValueInt()) {
                              this.glowstoneClock++;
                              return;
                           }

                           randomInt = MathUtils.randomInt(1, 100);
                           if (randomInt <= this.glowstoneChance.getValueInt()) {
                              this.glowstoneClock = 0;
                              if (this.clickSimulation.getValue()) {
                                 MouseSimulation.mouseClick(1);
                              }

                              WorldUtils.placeBlock(hit, true);
                           }
                        }
                     }
                  }

                  if (BlockUtils.isAnchorCharged(hit.getBlockPos())) {
                     int slot = this.explodeSlot.getValueInt() - 1;
                     if (this.mc.player.getInventory().selectedSlot != slot) {
                        if (this.switchClock != this.switchDelay.getValueInt()) {
                           this.switchClock++;
                           return;
                        }

                        if (randomInt <= this.switchChance.getValueInt()) {
                           this.switchClock = 0;
                           this.mc.player.getInventory().selectedSlot = slot;
                        }
                     }

                     if (this.mc.player.getInventory().selectedSlot == slot) {
                        if (this.explodeClock != this.explodeDelay.getValueInt()) {
                           this.explodeClock++;
                           return;
                        }

                        randomInt = MathUtils.randomInt(1, 100);
                        if (randomInt <= this.explodeChance.getValueInt()) {
                           this.explodeClock = 0;
                           if (!this.onlyCharge.getValue()) {
                              if (this.clickSimulation.getValue()) {
                                 MouseSimulation.mouseClick(1);
                              }

                              WorldUtils.placeBlock(hit, true);
                              this.ownedAnchors.remove(hit.getBlockPos());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      if (this.mc.crosshairTarget instanceof BlockHitResult hitResult && hitResult.getType() == Type.BLOCK) {
         if (this.mc.player.getMainHandStack().getItem() == Items.RESPAWN_ANCHOR) {
            Direction dir = hitResult.getSide();
            BlockPos pos = hitResult.getBlockPos();
            if (!this.mc.world.getBlockState(pos).isReplaceable()) {
               switch (dir) {
                  case UP:
                     this.ownedAnchors.add(pos.add(0, 1, 0));
                     break;
                  case DOWN:
                     this.ownedAnchors.add(pos.add(0, -1, 0));
                     break;
                  case EAST:
                     this.ownedAnchors.add(pos.add(1, 0, 0));
                     break;
                  case WEST:
                     this.ownedAnchors.add(pos.add(-1, 0, 0));
                     break;
                  case NORTH:
                     this.ownedAnchors.add(pos.add(0, 0, -1));
                     break;
                  case SOUTH:
                     this.ownedAnchors.add(pos.add(0, 0, 1));
               }
            } else {
               this.ownedAnchors.add(pos);
            }
         }

         BlockPos bp = hitResult.getBlockPos();
         if (BlockUtils.isAnchorCharged(bp)) {
            this.ownedAnchors.remove(bp);
         }
      }
   }
}
