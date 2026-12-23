package com.kingodogo.buildscape.mixinsupport;

import com.kingodogo.buildscape.block.CushionSurface;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Losslessly migrates legacy BuildScape cushion NBT ({@code Color}, {@code Pos}, {@code SupportPos})
 * onto vanilla {@link Cushion} entities introduced in 26.3.
 */
public final class CushionEntityMigration {
    private CushionEntityMigration() {}

    public static boolean migrateLegacySaveData(Cushion cushion, ValueInput input) {
        if (cushion == null || input == null) {
            return false;
        }
        // Native vanilla cushion payload — leave vanilla deserialization untouched.
        if (input.read("block_pos", BlockPos.CODEC).isPresent() || input.getString("color").isPresent()) {
            return false;
        }
        // Neither legacy color nor support anchor present — not a BuildScape cushion payload.
        if (input.getInt("Color").isEmpty() && input.getLong("SupportPos").isEmpty()) {
            return false;
        }

        int colorId = input.getIntOr("Color", 0);
        DyeColor dye = (colorId >= 0 && colorId < 16) ? DyeColor.byId(colorId) : DyeColor.WHITE;
        cushion.setColor(dye);
        cushion.setDeltaMovement(Vec3.ZERO);

        double x = cushion.getX();
        double y = cushion.getY();
        double z = cushion.getZ();

        Optional<Vec3> explicitPos = input.read("Pos", Vec3.CODEC);
        if (explicitPos.isPresent()) {
            Vec3 pos = explicitPos.get();
            if (Double.isFinite(pos.x) && Double.isFinite(pos.y) && Double.isFinite(pos.z)) {
                x = pos.x;
                y = pos.y;
                z = pos.z;
            }
        } else if (input.getLong("SupportPos").isPresent()) {
            BlockPos support = BlockPos.of(input.getLongOr("SupportPos", 0L));
            double localX = input.getDoubleOr("SupportLocalX", 0.5);
            double localZ = input.getDoubleOr("SupportLocalZ", 0.5);
            double top = 1.0;
            Level level = cushion.level();
            if (level != null && level.isLoaded(support)) {
                double surface = CushionSurface.topAt(
                        level.getBlockState(support).getCollisionShape(level, support),
                        localX,
                        localZ
                );
                if (!Double.isNaN(surface)) {
                    top = surface;
                }
            }
            x = support.getX() + 0.5;
            y = support.getY() + top;
            z = support.getZ() + 0.5;
        }

        cushion.setPosRaw(x, y, z);
        cushion.setPos(x, y, z);
        cushion.setOldPosAndRot();
        return true;
    }
}
