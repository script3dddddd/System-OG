package dlindustries.vigillant.system.mixin;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.event.EventManager;
import dlindustries.vigillant.system.event.events.AttackListener;
import dlindustries.vigillant.system.event.events.BlockBreakingListener;
import dlindustries.vigillant.system.event.events.ItemUseListener;
import dlindustries.vigillant.system.event.events.ResolutionListener;
import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.modules.optimizer.PlacementOptimizer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MinecraftClient.class})
public class MinecraftClientMixin {
   @Shadow
   public @Nullable ClientWorld world;
   @Shadow
   @Final
   private Window window;
   @Shadow
   public ClientPlayerEntity player;
   @Shadow
   private int itemUseCooldown;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void onTick(CallbackInfo ci) {
      if (this.world != null) {
         TickListener.TickEvent event = new TickListener.TickEvent();
         EventManager.fire(event);
         PlacementOptimizer optimizer = (PlacementOptimizer)system.INSTANCE.getModuleManager().getModule(PlacementOptimizer.class);
         if (optimizer != null && optimizer.isEnabled()) {
            Item held = this.player.getMainHandStack().getItem();
            int desiredDelay = getDelay(held, optimizer);
            if (desiredDelay >= 0) {
               if (desiredDelay == 0) {
                  this.itemUseCooldown = 0;
               } else if (this.itemUseCooldown > desiredDelay) {
                  this.itemUseCooldown = desiredDelay - 1;
               }
            }
         }
      }

   }

   @Unique
   private static int getDelay(Item held, PlacementOptimizer optimizer) {
      int desiredDelay = -1;
      if (held instanceof BlockItem) {
         desiredDelay = optimizer.getBlockDelay();
      } else if (held == Items.END_CRYSTAL) {
         desiredDelay = optimizer.getCrystalDelay();
      } else if (held == Items.TOTEM_OF_UNDYING | held == Items.AIR | held == Items.NETHERITE_PICKAXE | held == Items.DIAMOND_PICKAXE | held == Items.IRON_PICKAXE | held == Items.STONE_PICKAXE | held == Items.WOODEN_PICKAXE | held == Items.NETHERITE_AXE | held == Items.DIAMOND_AXE | held == Items.IRON_AXE | held == Items.STONE_AXE | held == Items.WOODEN_AXE | held == Items.GLOWSTONE_DUST | held == Items.COAL | held == Items.DIAMOND | held == Items.EMERALD | held == Items.NETHERITE_INGOT | held == Items.IRON_INGOT | held == Items.RAW_COPPER | held == Items.COPPER_INGOT | held == Items.RAW_IRON | held == Items.RAW_GOLD | held == Items.GOLD_INGOT | held == Items.ARROW | held == Items.TNT_MINECART | held == Items.AMETHYST_SHARD | held == Items.FLINT | held == Items.FLINT_AND_STEEL | held == Items.MACE | held == Items.SHEARS | held == Items.TIPPED_ARROW | held == Items.ARROW | held == Items.SPECTRAL_ARROW | held == Items.NETHERITE_SWORD | held == Items.DIAMOND_SWORD | held == Items.IRON_SWORD | held == Items.STONE_SWORD | held == Items.WOODEN_SWORD | held == Items.NETHERITE_SHOVEL | held == Items.DIAMOND_SHOVEL | held == Items.IRON_SHOVEL | held == Items.STONE_SHOVEL | held == Items.WOODEN_SHOVEL | held == Items.NETHERITE_HOE | held == Items.DIAMOND_HOE | held == Items.IRON_HOE | held == Items.STONE_HOE | held == Items.WOODEN_HOE) {
         desiredDelay = optimizer.getItemDelay();
      }

      return desiredDelay;
   }

   @Inject(
      method = {"onResolutionChanged"},
      at = {@At("HEAD")}
   )
   private void onResolutionChanged(CallbackInfo ci) {
      EventManager.fire(new ResolutionListener.ResolutionEvent(this.window));
   }

   @Inject(
      method = {"doItemUse"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onItemUse(CallbackInfo ci) {
      ItemUseListener.ItemUseEvent event = new ItemUseListener.ItemUseEvent();
      EventManager.fire(event);
      if (event.isCancelled()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"doAttack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onAttack(CallbackInfoReturnable<Boolean> cir) {
      AttackListener.AttackEvent event = new AttackListener.AttackEvent();
      EventManager.fire(event);
      if (event.isCancelled()) {
         cir.setReturnValue(false);
      }

   }

   @Inject(
      method = {"handleBlockBreaking"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onBlockBreaking(boolean breaking, CallbackInfo ci) {
      BlockBreakingListener.BlockBreakingEvent event = new BlockBreakingListener.BlockBreakingEvent();
      EventManager.fire(event);
      if (event.isCancelled()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"stop"},
      at = {@At("HEAD")}
   )
   private void onClose(CallbackInfo ci) {
      system.INSTANCE.getProfileManager().saveProfile();
   }
}
