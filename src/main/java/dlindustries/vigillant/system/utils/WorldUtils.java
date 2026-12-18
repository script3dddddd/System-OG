package dlindustries.vigillant.system.utils;

import dlindustries.vigillant.system.system;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.chunk.WorldChunk;

public final class WorldUtils {
   public static boolean isDeadBodyNearby() {
      return system.mc.world.getPlayers().parallelStream().filter((e) -> e != system.mc.player).filter((e) -> e.squaredDistanceTo(system.mc.player) <= (double)36.0F).anyMatch(LivingEntity::isDead);
   }

   public static Entity findNearestEntity(PlayerEntity toPlayer, float radius, boolean seeOnly) {
      float mr = Float.MAX_VALUE;
      Entity entity = null;

      assert system.mc.world != null;

      for(Entity e : system.mc.world.getEntities()) {
         float d = e.distanceTo(toPlayer);
         if (e != toPlayer && d <= radius && system.mc.player.canSee(e) == seeOnly && d < mr) {
            mr = d;
            entity = e;
         }
      }

      return entity;
   }

   public static double distance(Vec3d fromVec, Vec3d toVec) {
      return Math.sqrt(Math.pow(toVec.x - fromVec.x, (double)2.0F) + Math.pow(toVec.y - fromVec.y, (double)2.0F) + Math.pow(toVec.z - fromVec.z, (double)2.0F));
   }

   public static PlayerEntity findNearestPlayer(PlayerEntity toPlayer, float range, boolean seeOnly, boolean excludeFriends) {
      float minRange = Float.MAX_VALUE;
      PlayerEntity minPlayer = null;

      for(PlayerEntity player : system.mc.world.getPlayers()) {
         float distance = (float)distance(toPlayer.getPos(), player.getPos());
         if (player != toPlayer && distance <= range && player.canSee(toPlayer) == seeOnly && distance < minRange) {
            minRange = distance;
            minPlayer = player;
         }
      }

      return minPlayer;
   }

   public static Vec3d getPlayerLookVec(float yaw, float pitch) {
      float f = pitch * ((float)Math.PI / 180F);
      float g = -yaw * ((float)Math.PI / 180F);
      float h = MathHelper.cos(g);
      float i = MathHelper.sin(g);
      float j = MathHelper.cos(f);
      float k = MathHelper.sin(f);
      return new Vec3d((double)(i * j), (double)(-k), (double)(h * j));
   }

   public static Vec3d getPlayerLookVec(PlayerEntity player) {
      return getPlayerLookVec(player.getYaw(), player.getPitch());
   }

   public static HitResult getHitResult(double radius) {
      return getHitResult(system.mc.player, false, system.mc.player.getYaw(), system.mc.player.getPitch(), radius);
   }

   public static HitResult getHitResult(PlayerEntity entity, boolean ignoreInvisibles, float yaw, float pitch, double distance) {
      if (entity != null && system.mc.world != null) {
         Vec3d cameraPosVec = entity.getCameraPosVec(RenderTickCounter.ONE.getTickDelta(true));
         Vec3d rotationVec = getPlayerLookVec(yaw, pitch);
         Vec3d range = cameraPosVec.add(rotationVec.x * distance, rotationVec.y * distance, rotationVec.z * distance);
         HitResult result = system.mc.world.raycast(new RaycastContext(cameraPosVec, range, ShapeType.OUTLINE, FluidHandling.NONE, entity));
         double e = distance * distance;
         if (result != null) {
            e = result.getPos().squaredDistanceTo(cameraPosVec);
         }

         Vec3d vec3d3 = cameraPosVec.add(rotationVec.x * distance, rotationVec.y * distance, rotationVec.z * distance);
         Box box = entity.getBoundingBox().stretch(rotationVec.multiply(distance)).expand((double)1.0F, (double)1.0F, (double)1.0F);
         EntityHitResult entityHitResult = ProjectileUtil.raycast(entity, cameraPosVec, vec3d3, box, (entityx) -> !entityx.isSpectator() && entityx.canHit() && (!entityx.isInvisible() || !ignoreInvisibles), e);
         if (entityHitResult != null) {
            Vec3d vec3d4 = entityHitResult.getPos();
            double g = cameraPosVec.squaredDistanceTo(vec3d4);
            if (distance > distance && g > Math.pow(distance, (double)2.0F) || g < e || result == null) {
               result = (HitResult)(g > Math.pow(distance, (double)2.0F) ? BlockHitResult.createMissed(vec3d4, Direction.getFacing(rotationVec.x, rotationVec.y, rotationVec.z), BlockPos.ofFloored(vec3d4)) : entityHitResult);
            }
         }

         return result;
      } else {
         return null;
      }
   }

   public static void placeBlock(BlockHitResult blockHit, boolean swingHand) {
      ActionResult result = system.mc.interactionManager.interactBlock(system.mc.player, Hand.MAIN_HAND, blockHit);
      if (result.isAccepted() && result.shouldSwingHand() && swingHand) {
         system.mc.player.swingHand(Hand.MAIN_HAND);
      }

   }

   public static Stream<WorldChunk> getLoadedChunks() {
      int radius = Math.max(2, system.mc.options.getClampedViewDistance()) + 3;
      int diameter = radius * 2 + 1;
      ChunkPos center = system.mc.player.getChunkPos();
      ChunkPos min = new ChunkPos(center.x - radius, center.z - radius);
      ChunkPos max = new ChunkPos(center.x + radius, center.z + radius);
      return Stream.iterate(min, (pos) -> {
         int x = pos.x;
         int z = pos.z;
         ++x;
         if (x > max.x) {
            x = min.x;
            ++z;
         }

         if (z > max.z) {
            throw new IllegalStateException("Stream limit didn't work.");
         } else {
            return new ChunkPos(x, z);
         }
      }).limit((long)diameter * (long)diameter).filter((c) -> system.mc.world.isChunkLoaded(c.x, c.z)).map((c) -> system.mc.world.getChunk(c.x, c.z)).filter(Objects::nonNull);
   }

   public static boolean isShieldFacingAway(PlayerEntity player) {
      if (system.mc.player != null && player != null) {
         Vec3d toAttacker = new Vec3d(system.mc.player.getX() - player.getX(), (double)0.0F, system.mc.player.getZ() - player.getZ());
         if (toAttacker.lengthSquared() < 1.0E-6) {
            return false;
         } else {
            Vec3d facing = player.getRotationVector(0.0F, player.getHeadYaw());
            return facing.dotProduct(toAttacker.normalize()) <= (double)0.0F;
         }
      } else {
         return false;
      }
   }

   public static boolean isTool(ItemStack itemStack) {
      if (!(itemStack.getItem() instanceof ToolItem)) {
         return false;
      } else {
         ToolMaterial material = ((ToolItem)itemStack.getItem()).getMaterial();
         return material == ToolMaterials.DIAMOND || material == ToolMaterials.NETHERITE;
      }
   }

   public static boolean isCrit(PlayerEntity player, Entity target) {
      return player.getAttackCooldownProgress(0.5F) > 0.9F && player.fallDistance > 0.0F && !player.isOnGround() && !player.isClimbing() && !player.isSubmergedInWater() && !player.hasStatusEffect(StatusEffects.BLINDNESS) && target instanceof LivingEntity;
   }

   public static void hitEntity(Entity entity, boolean swingHand) {
      system.mc.interactionManager.attackEntity(system.mc.player, entity);
      if (swingHand) {
         system.mc.player.swingHand(Hand.MAIN_HAND);
      }

   }
}
