package net.j40climb.frenchies.compat.create;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ExerciseWheelClient {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ExerciseWheel.TYPE.get(), ExerciseWheelRenderer::new);
    }
}
