package com.kingodogo.buildscape.mixin.fabric;

import com.kingodogo.buildscape.event.ModCommonEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LargeFireball.class)
public abstract class FireballGriefingMixin {
    // 26.4 release delegates mob griefing checks to explode(ServerLevel), while 26.4-pre-1 checks directly in onHit(HitResult).
    @Redirect(method = "explode", require = 0, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object buildscape$griefingExplode(GameRules rules, GameRule<?> rule) {
        return buildscape$checkMobGriefing(rules, rule);
    }

    @Redirect(method = "onHit", require = 0, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object buildscape$griefingOnHit(GameRules rules, GameRule<?> rule) {
        return buildscape$checkMobGriefing(rules, rule);
    }

    private Object buildscape$checkMobGriefing(GameRules rules, GameRule<?> rule) {
        Entity entity = (Entity) (Object) this;
        if (rule == GameRules.MOB_GRIEFING && ModCommonEvents.isMobGriefingDisabled(entity, entity.level())) return false;
        return rules.get(rule);
    }
}
