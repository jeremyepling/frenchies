package net.j40climb.frenchies.common.entity.frenchie.agility;

import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;

import net.j40climb.frenchies.common.entity.frenchie.CompanionSettings;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;

import java.util.Arrays;
import java.util.List;

public final class AgilityBatonItem extends Item {
    private static final String COURSE = "frenchies:agility_course";
    private static final String DIMENSION = "dimension";
    private static final String OBSTACLES = "obstacles";
    private static final int MAX_OBSTACLES = 12;
    static final double MAX_LEG_DISTANCE = 12.0;

    public AgilityBatonItem(Properties properties) {
        super(properties.stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.frenchies.agility_baton.record"),
                Component.translatable("item.frenchies.agility_baton.run")))));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (!(context.getLevel().getBlockState(pos).getBlock() instanceof AgilityObstacleBlock)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player && context.getLevel() instanceof ServerLevel level) {
            ItemStack stack = context.getItemInHand();
            if (!CompanionSettings.agilityEquipment()) {
                tell(player, "disabled");
            } else if (addObstacle(stack, level, pos, player.isShiftKeyDown())) {
                tell(player, "added", savedPositions(data(stack)).length, MAX_OBSTACLES);
            } else {
                tell(player, "record_failed");
            }
        }
        return InteractionResult.SUCCESS;
    }

    public InteractionResult useOnDog(Player player, ItemStack stack, FrenchieEntity dog) {
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        if (!dog.isTame() || !dog.isOwnedBy(owner)) {
            tell(owner, "not_owned");
        } else if (!CompanionSettings.agilityEquipment()) {
            tell(owner, "disabled");
        } else if (dog.agility().isActive()) {
            dog.agility().cancel();
        } else {
            CompoundTag course = data(stack);
            long[] positions = savedPositions(course);
            if (positions.length == 0) {
                tell(owner, "empty");
            } else if (!dimension((ServerLevel) owner.level()).equals(course.getStringOr(DIMENSION, ""))) {
                tell(owner, "wrong_dimension");
            } else {
                List<BlockPos> stops = Arrays.stream(positions).mapToObj(BlockPos::of).toList();
                dog.agility().request(owner, stops);
            }
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean addObstacle(ItemStack stack, ServerLevel level, BlockPos pos, boolean reset) {
        if (!(stack.getItem() instanceof AgilityBatonItem) || !level.hasChunkAt(pos)
                || !(level.getBlockState(pos).getBlock() instanceof AgilityObstacleBlock)) return false;
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag course = reset ? new CompoundTag() : all.getCompoundOrEmpty(COURSE);
        long[] positions = savedPositions(course);
        String currentDimension = dimension(level);
        if (positions.length == MAX_OBSTACLES) return false;
        if (positions.length > 0) {
            BlockPos previous = BlockPos.of(positions[positions.length - 1]);
            if (!currentDimension.equals(course.getStringOr(DIMENSION, "")) || previous.equals(pos)
                    || previous.distSqr(pos) > MAX_LEG_DISTANCE * MAX_LEG_DISTANCE) return false;
        }
        long[] updated = Arrays.copyOf(positions, positions.length + 1);
        updated[positions.length] = pos.asLong();
        course.putString(DIMENSION, currentDimension);
        course.putLongArray(OBSTACLES, updated);
        all.put(COURSE, course);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
        return true;
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(COURSE);
    }

    private static long[] savedPositions(CompoundTag course) {
        return course.getLongArray(OBSTACLES).filter(positions -> positions.length <= MAX_OBSTACLES)
                .orElseGet(() -> new long[0]);
    }

    private static String dimension(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    static void tell(ServerPlayer player, String key, Object... args) {
        CompanionMessages.overlay(player, Component.translatable("frenchie.frenchies.agility." + key, args));
    }
}
