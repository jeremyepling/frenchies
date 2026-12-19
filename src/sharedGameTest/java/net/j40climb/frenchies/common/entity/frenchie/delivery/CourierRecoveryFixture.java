package net.j40climb.frenchies.common.entity.frenchie.delivery;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class CourierRecoveryFixture {
    private CourierRecoveryFixture() {}

    public static boolean start(FrenchieEntity dog, ServerPlayer owner) {
        return dog.delivery().start(owner, InteractionHand.MAIN_HAND, owner, null, null);
    }
}
