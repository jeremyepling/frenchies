package net.j40climb.frenchies.common.entity.frenchie.owner;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.logistics.LogisticsPlatform;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.CompanionOrders;
import net.j40climb.frenchies.setup.FrenchieNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class OwnerMenu {
    public enum Action {
        FOLLOW, SIT, STAY, CARRY, OPEN_BACKPACK, REMOVE_BACKPACK,
        PAUSE_JOB, RESUME_JOB, CANCEL_JOB, BRINDLE, FAWN, PUT_DOWN, SEND_PACKAGE, CLEAR_ROUTE;

        String key() { return name().toLowerCase(Locale.ROOT); }
        public String commandKey() {
            // Keep recovery for previously assigned dogs without advertising Create commands.
            return this == CLEAR_ROUTE && !LogisticsPlatform.available() ? "recover" : key();
        }
        int bit() { return 1 << ordinal(); }
    }

    private static boolean canAccess(ServerPlayer owner, FrenchieEntity dog) {
        return dog.canOwnerInteract(owner) && owner.getMainHandItem().isEmpty();
    }

    public static void open(ServerPlayer owner, FrenchieEntity dog) {
        if (!canAccess(owner, dog)) return;
        var orders = CompanionOrders.of(dog);
        var mode = orders.mode() == CompanionOrders.Mode.STAY ? Action.STAY : dog.isOrderedToSit() ? Action.SIT : Action.FOLLOW;
        // Show the next order. Follow also recalls a dog dismissed to its bed.
        var nextOrder = mode == Action.FOLLOW ? Action.SIT : Action.FOLLOW;
        int actions = 0;
        for (Action action : Action.values()) {
            if ((action == Action.FOLLOW || action == Action.SIT) && action != nextOrder) continue;
            if (available(owner, dog, action, orders)) actions |= action.bit();
        }
        var order = label("mode." + mode.key());
        String activity = job(dog, orders.job());
        var status = activity.equals("idle")
                ? order
                : Component.translatable("frenchie.frenchies.owner.status", order, label("job." + activity));
        Optional<UUID> route = (actions & Action.CLEAR_ROUTE.bit()) != 0
                ? Optional.of(dog.logistics().clearToken()) : Optional.empty();
        FrenchieNetworking.sendOwnerMenu(owner, new OwnerMenuPayload(dog.getUUID(), dog.getDisplayName(), status, actions, route));
    }

    // Use the saved identity on the server. The attachment sent to clients only contains appearance.
    private static boolean canManagePacked(ServerPlayer owner, FrontpackData pack) {
        return owner.isAlive() && !owner.isSpectator() && owner.getMainHandItem().isEmpty()
                && pack != null && pack.hasCarriedFrenchie()
                && CompanionNbt.uuid(pack.frenchieNBT(), "Owner").filter(owner.getUUID()::equals).isPresent();
    }

    public static boolean openPacked(ServerPlayer owner) {
        var pack = FrontpackAttachments.packOrNull(owner);
        if (!owner.isShiftKeyDown() || !canManagePacked(owner, pack)) return false;
        var id = CompanionNbt.uuid(pack.frenchieNBT(), "UUID");
        if (id.isEmpty()) return false;
        var name = CompanionNbt.customName(pack.frenchieNBT(), owner.registryAccess())
                .orElseGet(() -> FrenchieRegistry.FRENCHIE.get().getDescription());
        var status = label("packed");
        FrenchieNetworking.sendOwnerMenu(owner, new OwnerMenuPayload(id.get(), name, status, Action.PUT_DOWN.bit(), Optional.empty()));
        return true;
    }

    private static String job(FrenchieEntity dog, CompanionOrders.Job job) {
        if (job == CompanionOrders.Job.IDLE && dog.logistics().assigned()) return "paused";
        return job.name().toLowerCase(Locale.ROOT);
    }

    private static boolean available(ServerPlayer owner, FrenchieEntity dog, Action action, CompanionOrders orders) {
        return switch (action) {
            case PUT_DOWN -> false;
            case BRINDLE -> dog.getVariant() != FrenchieVariant.BRINDLE;
            case FAWN -> dog.getVariant() != FrenchieVariant.FAWN;
            case FOLLOW, SIT, SEND_PACKAGE -> orders.free();
            case STAY -> dog.canDismissToBed(owner);
            case CARRY -> FrontpackEvents.canCarry(owner, dog);
            case OPEN_BACKPACK, REMOVE_BACKPACK -> dog.backpack().available();
            case PAUSE_JOB -> dog.logistics().active();
            case RESUME_JOB -> dog.logistics().canResume(owner);
            case CLEAR_ROUTE -> orders.canClearRoute() && dog.logistics().assigned() && !dog.logistics().hasUnresolvedCargo();
            case CANCEL_JOB -> !orders.canClearRoute() && !dog.delivery().hasUnresolvedParcel();
        };
    }

    public static boolean perform(ServerPlayer owner, FrenchieEntity dog, Action action) {
        if (!canAccess(owner, dog) || !available(owner, dog, action, CompanionOrders.of(dog))) return false;
        switch (action) {
            case PUT_DOWN -> { return false; }
            case BRINDLE -> dog.setVariant(FrenchieVariant.BRINDLE);
            case FAWN -> dog.setVariant(FrenchieVariant.FAWN);
            case FOLLOW -> dog.interruptFor(CompanionOrders.Interruption.FOLLOW);
            case SIT -> dog.sitDown();
            case STAY -> { return dog.dismissToBed(owner); }
            case CARRY -> { return FrontpackEvents.carry(owner, dog); }
            case SEND_PACKAGE -> {
                if (owner.getOffhandItem().getItem() instanceof net.minecraft.world.item.BundleItem) {
                    dog.delivery().openDialog(owner, InteractionHand.OFF_HAND);
                } else {
                    owner.sendSystemMessage(label("package_help"));
                }
            }
            case OPEN_BACKPACK -> dog.backpack().open(owner);
            case REMOVE_BACKPACK -> dog.backpack().remove(owner);
            case PAUSE_JOB -> dog.logistics().pause();
            case RESUME_JOB -> { return dog.logistics().resume(owner); }
            case CLEAR_ROUTE -> { return dog.logistics().clear(owner); }
            case CANCEL_JOB -> {
                if (dog.delivery().hasParcel() || dog.delivery().canUse()) {
                    return dog.delivery().collect(owner, InteractionHand.MAIN_HAND);
                }
                dog.stopOwnerJob(owner);
            }
        }
        return true;
    }

    public static int respond(ServerPlayer owner, UUID id, Action action) {
        if (action == Action.PUT_DOWN) {
            var pack = FrontpackAttachments.packOrNull(owner);
            if (canManagePacked(owner, pack) && CompanionNbt.uuid(pack.frenchieNBT(), "UUID").filter(id::equals).isPresent()) {
                return FrontpackEvents.putDown(owner) ? 1 : 0;
            }
        }
        if (owner.level().getEntity(id) instanceof FrenchieEntity dog && perform(owner, dog, action)) return 1;
        CompanionMessages.overlay(owner, label("unavailable"));
        return 0;
    }

    static Component label(String key) { return Component.translatable("frenchie.frenchies.owner." + key); }
}
