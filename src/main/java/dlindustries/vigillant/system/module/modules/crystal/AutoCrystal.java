package dlindustries.vigillant.system.module.modules.crystal;

import dlindustries.vigillant.system.event.events.ItemUseListener;
import dlindustries.vigillant.system.event.events.TickListener;
import dlindustries.vigillant.system.module.Category;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.KeybindSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.utils.BlockUtils;
import dlindustries.vigillant.system.utils.CrystalUtils;
import dlindustries.vigillant.system.utils.EncryptedString;
import dlindustries.vigillant.system.utils.InventoryUtils;
import dlindustries.vigillant.system.utils.KeyUtils;
import dlindustries.vigillant.system.utils.MathUtils;
import dlindustries.vigillant.system.utils.MouseSimulation;
import dlindustries.vigillant.system.utils.WorldUtils;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Direction;

public final class AutoCrystal extends Module implements TickListener, ItemUseListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), 1, false)
      .setDescription(EncryptedString.of("Key that does the crystalling"));
   private final NumberSetting placeDelay = new NumberSetting(EncryptedString.of("Place Delay"), 0.0, 20.0, 2.0, 1.0);
   private final NumberSetting breakDelay = new NumberSetting(EncryptedString.of("Break Delay"), 0.0, 20.0, 2.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting(EncryptedString.of("Place Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final NumberSetting breakChance = new NumberSetting(EncryptedString.of("Break Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final BooleanSetting stopOnKill = new BooleanSetting(EncryptedString.of("Loot protect"), false)
      .setDescription(EncryptedString.of("Won't crystal if a dead player is nearby"));
   private final BooleanSetting fakePunch = new BooleanSetting(EncryptedString.of("Fake Punch"), false)
      .setDescription(EncryptedString.of("Will hit every entity and block if you miss a hitcrystal"));
   private final BooleanSetting clickSimulation = new BooleanSetting(EncryptedString.of("Click Simulation"), true)
      .setDescription(EncryptedString.of("Makes the CPS hud think you're legit"));
   private final BooleanSetting damageTick = new BooleanSetting(EncryptedString.of("Damage Tick"), false)
      .setDescription(EncryptedString.of("Times your crystals for a perfect d-tap"));
   private final BooleanSetting antiWeakness = new BooleanSetting(EncryptedString.of("Anti-Weakness"), false)
      .setDescription(EncryptedString.of("Silently switches to a sword and then hits the crystal if you have weakness"));
   private final NumberSetting particleChance = new NumberSetting(EncryptedString.of("Particle Chance"), 0.0, 100.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("Adds block breaking particles to make it seem more legit from your POV (Only works with fake punch)"));
   private int placeClock;
   private int breakClock;
   public boolean crystalling;

   public AutoCrystal() {
      super(EncryptedString.of("Auto Crystal"), EncryptedString.of("Automatically crystals fast for you"), -1, Category.CRYSTAL);
      this.addSettings(
         new Setting[]{
            this.activateKey,
            this.placeDelay,
            this.breakDelay,
            this.placeChance,
            this.breakChance,
            this.stopOnKill,
            this.fakePunch,
            this.clickSimulation,
            this.damageTick,
            this.antiWeakness,
            this.particleChance
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.placeClock = 0;
      this.breakClock = 0;
      this.crystalling = false;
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
         boolean dontPlace = this.placeClock != 0;
         boolean dontBreak = this.breakClock != 0;
         if (!this.stopOnKill.getValue() || !WorldUtils.isDeadBodyNearby()) {
            int randomInt = MathUtils.randomInt(1, 100);
            if (dontPlace) {
               this.placeClock--;
            }

            if (dontBreak) {
               this.breakClock--;
            }

            if (!this.mc.player.isUsingItem()) {
               if (!this.damageTick.getValue() || !this.damageTickCheck()) {
                  if (this.activateKey.getKey() != -1 && !KeyUtils.isKeyPressed(this.activateKey.getKey())) {
                     this.placeClock = 0;
                     this.breakClock = 0;
                     this.crystalling = false;
                  } else {
                     this.crystalling = true;
                     if (this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL) {
                        if (this.mc.crosshairTarget instanceof BlockHitResult hit) {
                           if (this.mc.crosshairTarget.getType() == Type.BLOCK) {
                              if (!dontPlace
                                 && randomInt <= this.placeChance.getValueInt()
                                 && (
                                    BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN)
                                       || BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)
                                          && CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())
                                 )) {
                                 if (this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(1);
                                 }

                                 WorldUtils.placeBlock(hit, true);
                                 if (this.fakePunch.getValue()
                                    && (double)randomInt <= this.particleChance.getValue()
                                    && CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())
                                    && hit.getSide() == Direction.UP) {
                                    this.mc.particleManager.addBlockBreakingParticles(hit.getBlockPos(), hit.getSide());
                                 }

                                 this.placeClock = this.placeDelay.getValueInt();
                              }

                              if (this.fakePunch.getValue()) {
                                 if (!dontBreak && randomInt <= this.breakChance.getValueInt()) {
                                    if (BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN) || BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)) {
                                       return;
                                    }

                                    if (this.clickSimulation.getValue()) {
                                       if (!BlockUtils.isBlock(hit.getBlockPos(), Blocks.OBSIDIAN) && !BlockUtils.isBlock(hit.getBlockPos(), Blocks.BEDROCK)) {
                                          MouseSimulation.mouseClick(0);
                                       } else if (CrystalUtils.canPlaceCrystalClientAssumeObsidian(hit.getBlockPos())) {
                                          MouseSimulation.mouseClick(0);
                                       }
                                    }

                                    this.mc.interactionManager.attackBlock(hit.getBlockPos(), hit.getSide());
                                    this.mc.player.swingHand(Hand.MAIN_HAND);
                                    this.mc.particleManager.addBlockBreakingParticles(hit.getBlockPos(), hit.getSide());
                                    this.mc.interactionManager.updateBlockBreakingProgress(hit.getBlockPos(), hit.getSide());
                                    this.breakClock = this.breakDelay.getValueInt();
                                 }

                                 if (!dontPlace && randomInt <= this.placeChance.getValueInt() && dontBreak && this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(1);
                                 }
                              }
                           }

                           if (this.mc.crosshairTarget.getType() == Type.MISS && this.fakePunch.getValue()) {
                              if (!dontBreak && randomInt <= this.breakChance.getValueInt()) {
                                 if (this.mc.interactionManager.hasLimitedAttackSpeed()) {
                                    this.mc.attackCooldown = 10;
                                 }

                                 if (this.clickSimulation.getValue()) {
                                    MouseSimulation.mouseClick(0);
                                 }

                                 this.mc.player.resetLastAttackedTicks();
                                 this.mc.player.swingHand(Hand.MAIN_HAND);
                                 this.breakClock = this.breakDelay.getValueInt();
                              }

                              if (!dontPlace && randomInt <= this.placeChance.getValueInt() && dontBreak && this.clickSimulation.getValue()) {
                                 MouseSimulation.mouseClick(1);
                              }
                           }
                        }

                        randomInt = MathUtils.randomInt(1, 100);
                        if (this.mc.crosshairTarget instanceof EntityHitResult hit && !dontBreak && randomInt <= this.breakChance.getValueInt()) {
                           Entity entity = hit.getEntity();
                           if (!this.fakePunch.getValue() && !(entity instanceof EndCrystalEntity) && !(entity instanceof SlimeEntity)) {
                              return;
                           }

                           int previousSlot = this.mc.player.getInventory().selectedSlot;
                           if ((entity instanceof EndCrystalEntity || entity instanceof SlimeEntity) && this.antiWeakness.getValue() && this.cantBreakCrystal()
                              )
                            {
                              InventoryUtils.selectSword();
                           }

                           if (this.clickSimulation.getValue()) {
                              MouseSimulation.mouseClick(0);
                           }

                           WorldUtils.hitEntity(entity, true);
                           this.breakClock = this.breakDelay.getValueInt();
                           if (this.antiWeakness.getValue()) {
                              InventoryUtils.setInvSlot(previousSlot);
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
      if (this.mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL
         && this.mc.crosshairTarget instanceof BlockHitResult h
         && this.mc.crosshairTarget.getType() == Type.BLOCK
         && (BlockUtils.isBlock(h.getBlockPos(), Blocks.OBSIDIAN) || BlockUtils.isBlock(h.getBlockPos(), Blocks.BEDROCK))) {
         event.cancel();
      }
   }

   private boolean cantBreakCrystal() {
      assert this.mc.player != null;

      StatusEffectInstance weakness = this.mc.player.getStatusEffect(StatusEffects.WEAKNESS);
      StatusEffectInstance strength = this.mc.player.getStatusEffect(StatusEffects.STRENGTH);
      return weakness != null
         && (strength == null || strength.getAmplifier() <= weakness.getAmplifier())
         && !WorldUtils.isTool(this.mc.player.getMainHandStack());
   }

   private boolean damageTickCheck() {
      return this.mc
            .world
            .getPlayers()
            .parallelStream()
            .filter(e -> e != this.mc.player)
            .filter(e -> e.squaredDistanceTo(this.mc.player) < 36.0)
            .filter(e -> e.getLastAttacker() == null)
            .filter(e -> !e.isOnGround())
            .anyMatch(e -> e.hurtTime >= 2)
         && !(this.mc.player.getAttacking() instanceof PlayerEntity);
   }
}
