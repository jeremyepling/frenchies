package net.j40climb.frenchies.mixin;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Brain.class)
abstract class BrainTargetMixin {
    //? if >=26.1 {
    @ModifyVariable(method = {
            "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;)V",
            "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;J)V"
    }, at = @At("HEAD"), argsOnly = true, index = 2)
    private Object frenchies$skipCompanion(Object value, MemoryModuleType<?> memory) {
        return memory == MemoryModuleType.ATTACK_TARGET && FrenchieEntity.isProtectedMobTarget(value) ? null : value;
    }
    //?} else {
    /*@ModifyVariable(method = "setMemoryInternal", at = @At("HEAD"), argsOnly = true, index = 2)
    private java.util.Optional<? extends net.minecraft.world.entity.ai.memory.ExpirableValue<?>> frenchies$skipCompanion(
            java.util.Optional<? extends net.minecraft.world.entity.ai.memory.ExpirableValue<?>> value, MemoryModuleType<?> memory) {
        return memory == MemoryModuleType.ATTACK_TARGET && value.map(v -> FrenchieEntity.isProtectedMobTarget(v.getValue())).orElse(false)
                ? java.util.Optional.empty() : value;
    }
    *///?}
}
