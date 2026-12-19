package net.j40climb.frenchies.setup;

import net.j40climb.frenchies.Frenchies;
import net.j40climb.frenchies.common.block.CompanionFurnitureBlock;
import net.j40climb.frenchies.common.block.ToyBasketBlock;
import net.j40climb.frenchies.common.block.MailboxBlock;
import net.j40climb.frenchies.common.block.MailboxBlockEntity;
import net.j40climb.frenchies.common.block.ToyBasketBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityBatonItem;
import net.j40climb.frenchies.common.entity.frenchie.agility.AgilityObstacleBlock;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackElytraRecipe;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEquipment;
import net.j40climb.frenchies.common.entity.frenchie.play.PlayBubbleEntity;
import net.j40climb.frenchies.common.entity.frenchie.play.SqueakyToyProjectile;
import net.j40climb.frenchies.common.item.BubbleToyItem;
import net.j40climb.frenchies.common.item.DogBedItem;
import net.j40climb.frenchies.common.item.DogTreatItem;
import net.j40climb.frenchies.common.item.FrenchieWhistleItem;
import net.j40climb.frenchies.common.item.SqueakyToyItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.RecipeSerializer;
//? if >=26.1 {
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class FrenchieRegistry extends FrenchieRegistries {
    public static final ResourceKey<EntityType<?>> FRENCHIE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "frenchie"));

    public static final Supplier<EntityType<FrenchieEntity>> FRENCHIE = ENTITY_TYPES.register("frenchie",
            () -> EntityType.Builder.of(FrenchieEntity::new, MobCategory.CREATURE)
                    .sized(0.9f, 0.9f).build(FRENCHIE_KEY));

    public static final Supplier<Item> FRENCHIE_SPAWN_EGG = item("frenchie_spawn_egg", properties ->
            //? if >=26.1 {
            new SpawnEggItem(properties.spawnEgg(FRENCHIE.get())));
            //?} else {
            /*new SpawnEggItem(FRENCHIE.get(), 0xFFFFFF, 0xFFFFFF, properties));
            *///?}

    public static final Supplier<FrenchieWhistleItem> FRENCHIE_WHISTLE =
            item("frenchie_whistle",
                    properties -> new FrenchieWhistleItem(properties.stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(
                            Component.translatable("item.frenchies.frenchie_whistle.use"),
                            Component.translatable("item.frenchies.front_pack.whistle_release"),
                            Component.translatable("item.frenchies.frenchie_whistle.select"))))));
    public static final Supplier<SqueakyToyItem> SQUEAKY_TOY = item("squeaky_toy",
            properties -> new SqueakyToyItem(properties.component(DataComponents.LORE, new ItemLore(List.of(
                    Component.translatable("item.frenchies.squeaky_toy.squeak", Component.keybind("key.use")),
                    Component.translatable("item.frenchies.squeaky_toy.charge",
                            Component.keybind("key.use"), Component.keybind("key.use")))))));
    public static final Supplier<BubbleToyItem> BUBBLE_TOY = item("bubble_toy", BubbleToyItem::new);
    public static final List<Supplier<DogTreatItem>> DOG_TREATS = dogTreats();

    private static List<Supplier<DogTreatItem>> dogTreats() {
        // Registration is conditional as well as recipes; ordinary Frenchies has no dependency.
        //? if fabric {
        /*boolean present = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("farmersdelight");
        *///?} else {
        boolean present = net.neoforged.fml.ModList.get().isLoaded("farmersdelight");
        //?}
        if (!present) return List.of();
        return List.of(
                item("homemade_dog_biscuit", p -> new DogTreatItem(treatProperties(p), 2, false)),
                item("chicken_training_treat", p -> new DogTreatItem(treatProperties(p), 4, false)),
                item("hearty_dog_stew", p -> new DogTreatItem(treatProperties(p).stacksTo(16).craftRemainder(Items.BOWL), 8, true)));
    }

    private static Item.Properties treatProperties(Item.Properties properties) {
        return properties.component(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.frenchies.dog_treat.use"))));
    }
    public static final Supplier<Block> DOG_BED = furniture("dog_bed", SoundType.WOOL, CompanionFurnitureBlock.BED);
    public static final Supplier<Block> FEEDING_STATION = furniture("feeding_station", SoundType.WOOD, CompanionFurnitureBlock.FEEDING_STATION);
    public static final Supplier<Block> FOOD_BOWL = furniture("food_bowl", SoundType.WOOD, CompanionFurnitureBlock.BOWL);
    public static final Supplier<Block> WATER_BOWL = furniture("water_bowl", SoundType.WOOD, CompanionFurnitureBlock.BOWL);
    public static final Supplier<Block> TOY_BASKET = blockWithItem("toy_basket",
            properties -> new ToyBasketBlock(properties.sound(SoundType.WOOD)));
    public static final Supplier<BlockEntityType<ToyBasketBlockEntity>> TOY_BASKET_TYPE =
            BLOCK_ENTITY_TYPES.register("toy_basket", () ->
                    //? if fabric {
                    /*net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(
                            ToyBasketBlockEntity::new, TOY_BASKET.get()).build());
                    *///?} else if >=26.1 {
                    new BlockEntityType<>(ToyBasketBlockEntity::new, false, TOY_BASKET.get()));
                    //?} else {
                    /*BlockEntityType.Builder.of(ToyBasketBlockEntity::new, TOY_BASKET.get()).build(null));
                    *///?}
    public static final Supplier<Block> MAILBOX = blockWithItem("mailbox",
            properties -> new MailboxBlock(properties.sound(SoundType.WOOD).explosionResistance(1200.0F)
                    //? if >=26.3 {
                    /*.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)));
                    *///?} else {
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
                    //?}
    public static final Supplier<BlockEntityType<MailboxBlockEntity>> MAILBOX_TYPE =
            BLOCK_ENTITY_TYPES.register("mailbox", () ->
                    //? if fabric {
                    /*net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(
                            MailboxBlockEntity::new, MAILBOX.get()).build());
                    *///?} else if >=26.1 {
                    new BlockEntityType<>(MailboxBlockEntity::new, false, MAILBOX.get()));
                    //?} else {
                    /*BlockEntityType.Builder.of(MailboxBlockEntity::new, MAILBOX.get()).build(null));
                    *///?}
    public static final Supplier<Block> TETHER_POST = furniture("tether_post", SoundType.WOOD, CompanionFurnitureBlock.POST);
    public static final Supplier<Block> AGILITY_HURDLE = obstacle("agility_hurdle", AgilityObstacleBlock.Kind.HURDLE);
    public static final Supplier<Block> AGILITY_HOOP = obstacle("agility_hoop", AgilityObstacleBlock.Kind.HOOP);
    public static final Supplier<Block> AGILITY_WEAVE = obstacle("agility_weave", AgilityObstacleBlock.Kind.WEAVE);
    public static final Supplier<Block> AGILITY_RAMP = obstacle("agility_ramp", AgilityObstacleBlock.Kind.RAMP);
    public static final Supplier<Block> AGILITY_TUNNEL = obstacle("agility_tunnel", AgilityObstacleBlock.Kind.TUNNEL);
    public static final Supplier<AgilityBatonItem> AGILITY_BATON = item("agility_baton", AgilityBatonItem::new);
    private static final List<Supplier<Block>> FURNITURE = List.of(
            DOG_BED, FEEDING_STATION, TOY_BASKET, MAILBOX,
            AGILITY_HURDLE, AGILITY_HOOP, AGILITY_WEAVE, AGILITY_RAMP, AGILITY_TUNNEL);

    public static final Supplier<EntityType<PlayBubbleEntity>> PLAY_BUBBLE = ENTITY_TYPES.register("play_bubble",
            () -> EntityType.Builder.of(PlayBubbleEntity::new, MobCategory.MISC)
                    .sized(0.20F, 0.20F).noSave().noSummon().noLootTable().clientTrackingRange(4).updateInterval(2)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "play_bubble"))));

    public static final Supplier<EntityType<SqueakyToyProjectile>> THROWN_SQUEAKY_TOY = ENTITY_TYPES.register("thrown_squeaky_toy",
            () -> EntityType.Builder.<SqueakyToyProjectile>of(SqueakyToyProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).noSummon().noLootTable().clientTrackingRange(4).updateInterval(1)
                    //? if >=26.1 {
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Frenchies.MOD_ID, "thrown_squeaky_toy"))));
                    //?} else {
                    /*.build("frenchies:thrown_squeaky_toy"));
                    *///?}

    private static final ItemLore FRONT_PACK_LORE = new ItemLore(List.of(
            Component.translatable("item.frenchies.front_pack.equip"),
            FrontpackEquipment.releaseHint(),
            Component.translatable("item.frenchies.front_pack.whistle_release"),
            Component.translatable("item.frenchies.front_pack.dye")));

    //? if >=26.1 {
    public static final Supplier<Item> FRONT_PACK = item("front_pack",
            properties -> new Item(properties.stacksTo(1).equippable(EquipmentSlot.CHEST).component(DataComponents.LORE, FRONT_PACK_LORE)));

    public static final Supplier<Item> WINGED_FRONT_PACK = item("winged_front_pack",
            properties -> new Item(properties.durability(432).rarity(Rarity.EPIC).repairable(Items.PHANTOM_MEMBRANE)
                    .component(DataComponents.GLIDER, Unit.INSTANCE)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                            .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA).setAsset(EquipmentAssets.ELYTRA)
                            .setDamageOnHurt(false).build())
                    .component(DataComponents.LORE, FRONT_PACK_LORE)));
    //?} else {
    /*public static final Supplier<Item> FRONT_PACK = item("front_pack",
            properties -> new net.j40climb.frenchies.compat.FrontPackItem(properties.stacksTo(1).component(DataComponents.LORE, FRONT_PACK_LORE)));
    public static final Supplier<Item> WINGED_FRONT_PACK = item("winged_front_pack",
            properties -> new net.minecraft.world.item.ElytraItem(properties.durability(432).rarity(Rarity.EPIC)
                    .component(DataComponents.LORE, FRONT_PACK_LORE)));
    *///?}

    public static final Supplier<RecipeSerializer<FrontpackElytraRecipe>> FRONT_PACK_ELYTRA_RECIPE =
            RECIPE_SERIALIZERS.register("front_pack_elytra", () -> FrontpackElytraRecipe.SERIALIZER);

    //? if >=26.1 {
    public static final Supplier<TicketType> COURIER_STOP = TICKET_TYPES.register("courier_stop",
            () -> new TicketType(120, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_PERSIST));
    //?} else {
    /*public static final Supplier<TicketType<net.minecraft.world.level.ChunkPos>> COURIER_STOP = () -> CourierTicket.TYPE;
    private static class CourierTicket {
        static final TicketType<net.minecraft.world.level.ChunkPos> TYPE = TicketType.create("frenchies:courier_stop",
                java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 120);
    }
    *///?}

    public static final Supplier<SoundEvent> TOY_SQUEAK = SOUNDS.register("toy_squeak",
            () -> SoundEvent.createVariableRangeEvent(id("toy_squeak")));
    public static final Supplier<SoundEvent> FRENCHIE_SNORE = SOUNDS.register("frenchie_snore",
            () -> SoundEvent.createVariableRangeEvent(id("frenchie_snore")));

    private static <T extends Item> Supplier<T> item(String name, Function<Item.Properties, T> factory) {
        var key = ResourceKey.create(Registries.ITEM, id(name));
        return ITEMS.register(name, () -> factory.apply(new Item.Properties().setId(key)));
    }

    private static Supplier<Block> furniture(String name, SoundType sound, VoxelShape shape) {
        return blockWithItem(name, properties -> new CompanionFurnitureBlock(properties.sound(sound), shape));
    }

    private static Supplier<Block> obstacle(String name, AgilityObstacleBlock.Kind kind) {
        return blockWithItem(name, properties -> new AgilityObstacleBlock(kind, properties.sound(SoundType.WOOD)));
    }

    private static Supplier<Block> blockWithItem(String name, Function<BlockBehaviour.Properties, Block> factory) {
        var key = ResourceKey.create(Registries.BLOCK, id(name));
        Supplier<Block> block = BLOCKS.register(name, () -> factory.apply(
                BlockBehaviour.Properties.of().setId(key).strength(0.8F).noOcclusion()));
        item(name, properties -> {
            var blockItem = "dog_bed".equals(name)
                    ? new DogBedItem(block.get(), properties.useBlockDescriptionPrefix())
                    : new BlockItem(block.get(), properties.useBlockDescriptionPrefix());
            //? if fabric {
            /*blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
            *///?}
            return blockItem;
        });
        return block;
    }

    public static void creativeItems(ResourceKey<CreativeModeTab> tab, Consumer<Item> add) {
        if (tab == CreativeModeTabs.FOOD_AND_DRINKS) DOG_TREATS.forEach(treat -> add.accept(treat.get()));
        if (tab == CreativeModeTabs.SPAWN_EGGS) add.accept(FRENCHIE_SPAWN_EGG.get());
        if (tab == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            add.accept(FRENCHIE_WHISTLE.get());
            add.accept(SQUEAKY_TOY.get());
            add.accept(BUBBLE_TOY.get());
            add.accept(AGILITY_BATON.get());
            add.accept(FRONT_PACK.get());
            add.accept(WINGED_FRONT_PACK.get());
        }
        if (tab == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            FURNITURE.forEach(block -> add.accept(block.get().asItem()));
        }
    }

    //? if <26.1 {
    /*public static void registerCauldronWashing() {
        var interactions = net.minecraft.core.cauldron.CauldronInteraction.WATER.map();
        interactions.put(FRONT_PACK.get(), net.minecraft.core.cauldron.CauldronInteraction.DYED_ITEM);
        interactions.put(WINGED_FRONT_PACK.get(), net.minecraft.core.cauldron.CauldronInteraction.DYED_ITEM);
    }
    *///?}

    public static void bootstrap() {
        // Initialize all content before the loader binds its registries.
    }
}
