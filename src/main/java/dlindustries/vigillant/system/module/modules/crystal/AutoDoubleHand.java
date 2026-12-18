package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.event.events.HudListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.BlockUtils;
import dlindustries.vigillant.system.utils.CrystalUtils;
import dlindustries.vigillant.system.utils.DamageUtils;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.RotationUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class AutoDoubleHand extends Module implements HudListener {
   private final BooleanSetting stopOnCrystal = new BooleanSetting(EncryptedString.of("Stop On Crystal"), true)
      .setDescription(EncryptedString.of("Stops while Auto Crystal is running"));
   private final BooleanSetting checkShield = new BooleanSetting(EncryptedString.of("Check Shield"), true)
      .setDescription(EncryptedString.of("Checks if you're blocking with a shield"));
   private final BooleanSetting onPop = new BooleanSetting(EncryptedString.of("On Pop"), false)
      .setDescription(EncryptedString.of("Switches to a totem if you pop"));
   private final BooleanSetting onHealth = new BooleanSetting(EncryptedString.of("On Health"), false)
      .setDescription(EncryptedString.of("Switches to totem if low on health"));
   private final BooleanSetting predict = new BooleanSetting(EncryptedString.of("Predict Damage"), true);
   private final NumberSetting health = new NumberSetting(EncryptedString.of("Health"), 1.0, 20.0, 2.0, 1.0)
      .setDescription(EncryptedString.of("Health to trigger at"));
   private final BooleanSetting onGround = new BooleanSetting(EncryptedString.of("On Ground"), false)
      .setDescription(EncryptedString.of("Whether crystal damage is checked on ground or not"));
   private final BooleanSetting checkPlayers = new BooleanSetting(EncryptedString.of("Check Players"), true)
      .setDescription(EncryptedString.of("Checks for nearby players"));
   private final NumberSetting distance = new NumberSetting(EncryptedString.of("Distance"), 1.0, 10.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("Player distance"));
   private final BooleanSetting predictCrystals = new BooleanSetting(EncryptedString.of("Predict Crystals"), false);
   private final BooleanSetting checkAim = new BooleanSetting(EncryptedString.of("Check Aim"), true)
      .setDescription(EncryptedString.of("Checks if the opponent is aiming at obsidian"));
   private final BooleanSetting checkItems = new BooleanSetting(EncryptedString.of("Check Items"), true)
      .setDescription(EncryptedString.of("Checks if the opponent is holding crystals"));
   private final NumberSetting activatesAbove = new NumberSetting(EncryptedString.of("Activates Above"), 0.0, 4.0, 0.2, 0.1)
      .setDescription(EncryptedString.of("Height to trigger at"));
   private boolean belowHealth;
   private boolean offhandHasNoTotem;

   public AutoDoubleHand() {
      super(
         EncryptedString.of("Predict double hand"), EncryptedString.of("Automatically switches to your totem when you're about to pop"), -1, Category.CRYSTAL
      );
      this.addSettings(
         new Setting[]{
            this.stopOnCrystal,
            this.checkShield,
            this.onPop,
            this.onHealth,
            this.predict,
            this.health,
            this.onGround,
            this.checkPlayers,
            this.distance,
            this.predictCrystals,
            this.checkAim,
            this.checkItems,
            this.activatesAbove
         }
      );
      this.belowHealth = false;
      this.offhandHasNoTotem = false;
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
      if (this.mc.player != null) {
         if (!system.INSTANCE.getModuleManager().getModule(AutoCrystal.class).crystalling || !this.stopOnCrystal.getValue()) {
            double squaredDistance = this.distance.getValue() * this.distance.getValue();
            PlayerInventory inventory = this.mc.player.getInventory();
            if (!this.checkShield.getValue() || !this.mc.player.isBlocking()) {
               if (((ItemStack)inventory.offHand.get(0)).getItem() != Items.TOTEM_OF_UNDYING && this.onPop.getValue() && !this.offhandHasNoTotem) {
                  this.offhandHasNoTotem = true;
                  this.mc.player.getInventory().selectedSlot = 8;
               }

               if (((ItemStack)inventory.offHand.get(0)).getItem() == Items.TOTEM_OF_UNDYING) {
                  this.offhandHasNoTotem = false;
               }

               if ((double)this.mc.player.getHealth() <= this.health.getValue() && this.onHealth.getValue() && !this.belowHealth) {
                  this.belowHealth = true;
                  this.mc.player.getInventory().selectedSlot = 8;
               }

               if ((double)this.mc.player.getHealth() > this.health.getValue()) {
                  this.belowHealth = false;
               }

               if (this.predict.getValue()) {
                  if (!(this.mc.player.getHealth() > 19.0F)) {
                     if (this.onGround.getValue() || !this.mc.player.isOnGround()) {
                        if (!this.checkPlayers.getValue()
                           || !this.mc
                              .world
                              .getPlayers()
                              .parallelStream()
                              .filter(e -> e != this.mc.player)
                              .noneMatch(p -> this.mc.player.squaredDistanceTo(p) <= squaredDistance)) {
                           double above = this.activatesAbove.getValue();
                           int floor = (int)Math.floor(above);

                           for (int i = 1; i <= floor; i++) {
                              if (!this.mc.world.getBlockState(this.mc.player.getBlockPos().add(0, -i, 0)).isAir()) {
                                 return;
                              }
                           }

                           Vec3d playerPos = this.mc.player.getPos();
                           BlockPos playerBlockPos = new BlockPos((int)playerPos.x, (int)playerPos.y - (int)above, (int)playerPos.z);
                           if (this.mc.world.getBlockState(new BlockPos(playerBlockPos)).isAir()) {
                              List<EndCrystalEntity> crystals = this.nearbyCrystals();
                              ArrayList<Vec3d> pos = new ArrayList<>();
                              crystals.forEach(e -> pos.add(e.getPos()));
                              if (this.predictCrystals.getValue()) {
                                 Stream<BlockPos> s = BlockUtils.getAllInBoxStream(
                                       this.mc.player.getBlockPos().add(-6, -8, -6), this.mc.player.getBlockPos().add(6, 2, 6)
                                    )
                                    .filter(
                                       e -> this.mc.world.getBlockState(e).getBlock() == Blocks.OBSIDIAN
                                             || this.mc.world.getBlockState(e).getBlock() == Blocks.BEDROCK
                                    )
                                    .filter(CrystalUtils::canPlaceCrystalClient);
                                 if (this.checkAim.getValue()) {
                                    if (this.checkItems.getValue()) {
                                       s = s.filter(this::arePeopleAimingAtBlockAndHoldingCrystals);
                                    } else {
                                       s = s.filter(this::arePeopleAimingAtBlock);
                                    }
                                 }

                                 s.forEachOrdered(e -> pos.add(Vec3d.ofBottomCenter(e).add(0.0, 1.0, 0.0)));
                              }

                              for (Vec3d crys : pos) {
                                 double damage = (double)DamageUtils.crystalDamage(this.mc.player, crys);
                                 if (damage >= (double)(this.mc.player.getHealth() + this.mc.player.getAbsorptionAmount())) {
                                    this.mc.player.getInventory().selectedSlot = 8;
                                    break;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private List<EndCrystalEntity> nearbyCrystals() {
      Vec3d pos = this.mc.player.getPos();
      return this.mc.world.getEntitiesByClass(EndCrystalEntity.class, new Box(pos.add(-6.0, -6.0, -6.0), pos.add(6.0, 6.0, 6.0)), e -> true);
   }

   private boolean arePeopleAimingAtBlock(BlockPos block) {
      Vec3d[] eyesPos = new Vec3d[1];
      BlockHitResult[] hitResult = new BlockHitResult[1];
      return this.mc
         .world
         .getPlayers()
         .parallelStream()
         .filter(e -> e != this.mc.player)
         .anyMatch(
            e -> {
               eyesPos[0] = RotationUtils.getEyesPos(e);
               hitResult[0] = this.mc
                  .world
                  .raycast(
                     new RaycastContext(eyesPos[0], eyesPos[0].add(RotationUtils.getPlayerLookVec(e).multiply(4.5)), ShapeType.COLLIDER, FluidHandling.NONE, e)
                  );
               return hitResult[0] != null && hitResult[0].getBlockPos().equals(block);
            }
         );
   }

   private boolean arePeopleAimingAtBlockAndHoldingCrystals(BlockPos block) {
      Vec3d[] eyesPos = new Vec3d[1];
      BlockHitResult[] hitResult = new BlockHitResult[1];
      return this.mc
         .world
         .getPlayers()
         .parallelStream()
         .filter(e -> e != this.mc.player)
         .filter(e -> e.isHolding(Items.END_CRYSTAL))
         .anyMatch(
            e -> {
               eyesPos[0] = RotationUtils.getEyesPos(e);
               hitResult[0] = this.mc
                  .world
                  .raycast(
                     new RaycastContext(eyesPos[0], eyesPos[0].add(RotationUtils.getPlayerLookVec(e).multiply(4.5)), ShapeType.COLLIDER, FluidHandling.NONE, e)
                  );
               return hitResult[0] != null && hitResult[0].getBlockPos().equals(block);
            }
         );
   }
}
