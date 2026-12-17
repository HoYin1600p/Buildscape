package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.platform.Services;
import com.kingodogo.buildscape.rewards.PlayerUnlockManager;
import com.kingodogo.buildscape.rewards.RewardRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.server.commands.GiveCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;
import java.util.Collection;

@Mixin(GiveCommand.class)
public abstract class GiveCommandGuardMixin {

    @Inject(method = "giveItem", at = @At("HEAD"), cancellable = true)
    private static void buildscape$blockLockedRewardGive(
            CommandSourceStack source,
            ItemInput itemInput,
            Collection<ServerPlayer> targets,
            int count,
            CallbackInfoReturnable<Integer> cir
    ) {
        ItemStack preview = createPreviewStack(itemInput);
        if (preview == null || preview.isEmpty() || RewardRegistry.getByItemStack(preview) == null) {
            return;
        }
        for (ServerPlayer target : targets) {
            if (!PlayerUnlockManager.canCraftItem(target, preview)) {
                Services.PLATFORM.sendCommandFailure(source,
                        "Cannot give locked Buildscape Insider Reward item to players who have not unlocked it.");
                cir.setReturnValue(0);
                return;
            }
        }
    }

    private static ItemStack createPreviewStack(ItemInput itemInput) {
        if (itemInput == null) return ItemStack.EMPTY;
        // Compiled lookup first: the reflective names below only exist in Mojang-named runtimes.
        try {
            ItemStack direct = Services.PLATFORM.createGivePreviewStack(itemInput);
            if (direct != null) return direct;
        } catch (Throwable ignored) {
        }
        try {
            Method m = itemInput.getClass().getMethod("createItemStack", int.class);
            Object res = m.invoke(itemInput, 1);
            if (res instanceof ItemStack s) return s;
        } catch (NoSuchMethodException ignored) {
        } catch (Throwable ignored) {
            return ItemStack.EMPTY;
        }
        try {
            Method m = itemInput.getClass().getMethod("createItemStack", int.class, boolean.class);
            Object res = m.invoke(itemInput, 1, false);
            if (res instanceof ItemStack s) return s;
        } catch (Throwable ignored) {
        }
        return ItemStack.EMPTY;
    }
}
