/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.world;

import meteordevelopment.meteorclient.MixinPlugin;
import meteordevelopment.meteorclient.utils.entity.DamageUtils;
import net.caffeinemc.mods.lithium.common.explosion.DirectMappedPos2AABBsCache;
import net.caffeinemc.mods.lithium.common.explosion.ExplosionEntityRays;
import net.caffeinemc.mods.lithium.common.util.ArrayConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ExplosionEntityRaycasts {
    private static final BlockHitResult DUMMY_HIT = new BlockHitResult(Vec3.ZERO, Direction.NORTH, BlockPos.ZERO, false);
    private static final float kaboom_threshold = 600f;

    public static DamageUtils.RaycastFactory createDefaultRaycastFactory() {
        if (MixinPlugin.isLithiumPresent) {
            return (theContext, blockPos) -> {
                FasterExposureRaycastContext context = (FasterExposureRaycastContext) theContext;

                long posLong = blockPos.asLong();
                AABB[] aabbs = context.cache.getEntry(posLong);
                if (aabbs == null) {
                    BlockState state = context.getBlock(blockPos);

                    if (state.getBlock().getExplosionResistance() < kaboom_threshold) {
                        context.cache.cacheEntry(ArrayConstants.EMPTY_AABBS, posLong);
                        return null;
                    }

                    VoxelShape collisionShape = state.getCollisionShape(context.level, blockPos, context.collisionContext);
                    if (collisionShape.isEmpty()) {
                        aabbs = ArrayConstants.EMPTY_AABBS;
                    } else {
                        aabbs = collisionShape.toAabbs().toArray(AABB[]::new);
                    }

                    context.cache.cacheEntry(aabbs, posLong);
                }

                boolean wasHit = aabbs.length > 0 && ExplosionEntityRays.doesRayHitOffsetAABBVolumes(aabbs, blockPos, context.start, context.end);
                return wasHit ? DUMMY_HIT : null;
            };
        } else {
            return (context, blockPos) -> {
                BlockState blockState = context.getBlock(blockPos);
                if (blockState.getBlock().getExplosionResistance() < kaboom_threshold) return null;

                return blockState.getCollisionShape(context.level, blockPos, context.collisionContext).clip(context.start, context.end, blockPos);
            };
        }
    }

    public static DamageUtils.RaycastFactory createOverridingRaycastFactory(BlockPos overridingPos, BlockState overridingState) {
        if (MixinPlugin.isLithiumPresent) {
            return new DamageUtils.RaycastFactory() {
                private @Nullable AABB[] overridingAabbs;
                private float overridingExplosionResistance;

                private AABB[] getOverridingAabbs(FasterExposureRaycastContext context, BlockPos blockPos) {
                    if (overridingAabbs == null) {
                        VoxelShape collisionShape = overridingState.getCollisionShape(context.level, blockPos, context.collisionContext);
                        overridingAabbs = collisionShape.isEmpty() ? ArrayConstants.EMPTY_AABBS : collisionShape.toAabbs().toArray(AABB[]::new);
                        overridingExplosionResistance = overridingState.getBlock().getExplosionResistance();
                    }
                    return overridingAabbs;
                }

                @Override
                public BlockHitResult apply(DamageUtils.ExposureRaycastContext theContext, BlockPos blockPos) {
                    FasterExposureRaycastContext context = (FasterExposureRaycastContext) theContext;

                    AABB[] aabbs;
                    if (blockPos.equals(overridingPos)) {
                        aabbs = getOverridingAabbs(context, blockPos);
                        if (overridingExplosionResistance < kaboom_threshold) return null;
                    } else {
                        long posLong = blockPos.asLong();
                        aabbs = context.cache.getEntry(posLong);

                        if (aabbs == null) {
                            BlockState state = context.getBlock(blockPos);

                            // absolute misuse of the cache but fuck it we ball
                            if (state.getBlock().getExplosionResistance() < kaboom_threshold) {
                                context.cache.cacheEntry(ArrayConstants.EMPTY_AABBS, posLong);
                                return null;
                            }

                            VoxelShape collisionShape = state.getCollisionShape(context.level, blockPos, context.collisionContext);
                            if (collisionShape.isEmpty()) {
                                aabbs = ArrayConstants.EMPTY_AABBS;
                            } else {
                                aabbs = collisionShape.toAabbs().toArray(AABB[]::new);
                            }

                            context.cache.cacheEntry(aabbs, posLong);
                        }
                    }

                    boolean wasHit = aabbs.length > 0 && ExplosionEntityRays.doesRayHitOffsetAABBVolumes(aabbs, blockPos, context.start, context.end);
                    return wasHit ? DUMMY_HIT : null;
                }
            };
        } else {
            return (context, blockPos) -> {
                BlockState blockState;
                if (blockPos.equals(overridingPos)) blockState = overridingState;
                else {
                    blockState = context.getBlock(blockPos);
                    if (blockState.getBlock().getExplosionResistance() < kaboom_threshold) return null;
                }

                return blockState.getCollisionShape(context.level, blockPos, context.collisionContext).clip(context.start, context.end, blockPos);
            };
        }
    }

    public static DamageUtils.ExposureRaycastContext createExposureRaycastContext(Level level) {
        if (MixinPlugin.isLithiumPresent) {
            return new FasterExposureRaycastContext(level);
        } else {
            return new DamageUtils.ExposureRaycastContext(level);
        }
    }

    private static final class FasterExposureRaycastContext extends DamageUtils.ExposureRaycastContext {
        private final DirectMappedPos2AABBsCache cache = DirectMappedPos2AABBsCache.BLOCK_CACHE_TL.get();

        public FasterExposureRaycastContext(Level level) {
            super(level);
            this.cache.invalidate();
        }
    }
}
