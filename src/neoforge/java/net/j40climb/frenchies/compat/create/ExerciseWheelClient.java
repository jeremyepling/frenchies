package net.j40climb.frenchies.compat.create;

//? if <26.4 {
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//?} else {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}

public final class ExerciseWheelClient {
    //? if <26.4 {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ExerciseWheel.TYPE.get(), ExerciseWheelRenderer::new);
    }
    //?} else {
    /*public static void register(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            BlockEntityRendererProvider<ExerciseWheelEntity, ExerciseWheelRenderer.State> wheel = ExerciseWheelRenderer::new;
            helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ExerciseWheel.TYPE.get()), wheel);
        });
    }
    *///?}
}
