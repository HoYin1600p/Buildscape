package com.kingodogo.buildscape.block;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** A mirrored vertical stair must occupy exactly the mirrored volume of the original. */
@org.junit.jupiter.api.Tag("needs-vanilla-minecraft")
class VerticalStairMirrorTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static VoxelShape mirrored(VoxelShape shape, Mirror mirror) {
        VoxelShape result = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            VoxelShape part = switch (mirror) {
                case LEFT_RIGHT -> Shapes.box(box.minX, box.minY, 1 - box.maxZ, box.maxX, box.maxY, 1 - box.minZ);
                case FRONT_BACK -> Shapes.box(1 - box.maxX, box.minY, box.minZ, 1 - box.minX, box.maxY, box.maxZ);
                default -> Shapes.create(box);
            };
            result = Shapes.or(result, part);
        }
        return result;
    }

    @Test
    void cornerMirrorMatchesTheMirroredGeometry() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (Mirror mirror : Mirror.values()) {
                VoxelShape expected = mirrored(VerticalStairBlock.getShapeForFacing(facing), mirror);
                VoxelShape actual = VerticalStairBlock.getShapeForFacing(
                        OverlaySupport.mirrorCorner(facing, mirror));
                assertFalse(Shapes.joinIsNotEmpty(expected, actual, BooleanOp.NOT_SAME), facing + " " + mirror);
            }
        }
    }
}
