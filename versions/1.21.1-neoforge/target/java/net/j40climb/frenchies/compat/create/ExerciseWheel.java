package net.j40climb.frenchies.compat.create;

import net.j40climb.frenchies.Frenchies;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class ExerciseWheel {
    private static final String NAME = "exercise_wheel";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Frenchies.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Frenchies.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frenchies.MOD_ID);
    public static final Supplier<ExerciseWheelBlock> BLOCK = BLOCKS.register(NAME, () -> new ExerciseWheelBlock(
            BlockBehaviour.Properties.of()
                    .strength(2).sound(SoundType.WOOD).noOcclusion()));
    public static final Supplier<BlockItem> ITEM = ITEMS.register(NAME, () -> new BlockItem(BLOCK.get(),
            new Item.Properties()));
    public static final Supplier<BlockEntityType<ExerciseWheelEntity>> TYPE = TYPES.register(NAME,
            () -> BlockEntityType.Builder.of(ExerciseWheelEntity::new, BLOCK.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
    }
}
