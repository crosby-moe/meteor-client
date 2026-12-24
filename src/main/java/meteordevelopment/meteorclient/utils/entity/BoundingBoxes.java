/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoundingBoxes {
    private BoundingBoxes() {}

    public static BoundingBox around(Vec3 center, double expansion) {
        return new BoundingBox(
            Mth.floor(center.x - expansion), Mth.floor(center.y - expansion), Mth.floor(center.z - expansion),
            Mth.ceil(center.x + expansion), Mth.ceil(center.y + expansion), Mth.ceil(center.z + expansion)
        );
    }

    public static BoundingBox containing(AABB aabb) {
        return new BoundingBox(
            Mth.floor(aabb.minX), Mth.floor(aabb.minY), Mth.floor(aabb.minZ),
            Mth.ceil(aabb.maxX), Mth.ceil(aabb.maxY), Mth.ceil(aabb.maxZ)
        );
    }

    public static BoundingBox intersect(BoundingBox boxOne, BoundingBox boxTwo) {
        int minX = Math.max(boxOne.minX(), boxTwo.minX());
        int minY = Math.max(boxOne.minY(), boxTwo.minY());
        int minZ = Math.max(boxOne.minZ(), boxTwo.minZ());
        int maxX = Math.min(boxOne.maxX(), boxTwo.maxX());
        int maxY = Math.min(boxOne.maxY(), boxTwo.maxY());
        int maxZ = Math.min(boxOne.maxZ(), boxTwo.maxZ());
        return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static boolean hasVolume(BoundingBox box) {
        return box.minX() < box.maxX() && box.minY() < box.maxY() && box.minZ() < box.maxZ();
    }
}
