package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.BuildscapeCommon;
import com.kingodogo.buildscape.world.ModGameRules;
import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SavedDataStorage.class)
public abstract class SavedDataStorageMixin {
    @Redirect(method = "readTagFromDisk", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/datafix/DataFixTypes;update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"), require = 0)
    private CompoundTag buildscape$allowUnfixedModData(DataFixTypes type, DataFixer fixer,
            CompoundTag data, int oldVersion, int newVersion) {
        CompoundTag updated = type == null ? data : type.update(fixer, data, oldVersion, newVersion);
        if (type == DataFixTypes.SAVED_DATA_GAME_RULES && updated != null) {
            buildscape$migrateLegacyGameRules(updated);
        }
        return updated;
    }

    private static void buildscape$migrateLegacyGameRules(CompoundTag root) {
        CompoundTag rules = root.getCompound("data").orElse(null);
        if (rules == null) {
            return;
        }
        for (ModGameRules.Definition def : ModGameRules.definitions(false, false)) {
            String oldKey = def.name();
            if (!rules.contains(oldKey)) {
                continue;
            }
            String newKey = "buildscape:" + def.registryPath();
            boolean migrated = rules.contains(newKey);
            if (!migrated) {
                Tag raw = rules.get(oldKey);
                if (raw instanceof StringTag str) {
                    String value = str.value();
                    if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                        rules.putBoolean(newKey, Boolean.parseBoolean(value));
                        migrated = true;
                    }
                } else if (raw instanceof NumericTag num) {
                    rules.putBoolean(newKey, num.byteValue() != 0);
                    migrated = true;
                }
                if (!migrated) {
                    BuildscapeCommon.LOGGER.warn(
                            "Preserving legacy gamerule '{}' because value '{}' could not be migrated as a boolean",
                            oldKey, raw);
                }
            }
            if (migrated) {
                rules.remove(oldKey);
            }
        }
    }
}
