package net.j40climb.frenchies.common.entity.frenchie.owner;

import java.util.Locale;
import java.util.UUID;
import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.setup.FrenchieRegistry;
import net.j40climb.frenchies.common.entity.frenchie.CompanionMessages;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEvents;
import net.j40climb.frenchies.common.entity.frenchie.travel.ExplorerOutfit;
import net.j40climb.frenchies.setup.FrenchieNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public final class OwnerMenu {
    public enum Action {
        FOLLOW, SIT, STAY, CARRY, OPEN_BACKPACK, REMOVE_BACKPACK,
        PAUSE_JOB, RESUME_JOB, CANCEL_JOB, BRINDLE, FAWN, PUT_DOWN, SEND_PACKAGE;

        String key() { return name().toLowerCase(Locale.ROOT); }
        int bit() { return 1 << ordinal(); }
    }

    private static boolean canAccess(ServerPlayer owner, FrenchieEntity dog) {
        return dog.canOwnerInteract(owner) && owner.getMainHandItem().isEmpty();
    }

    public static void open(ServerPlayer owner, FrenchieEntity dog) {
        if (!canAccess(owner, dog)) return;
        int actions = 0;
        for (Action action : Action.values()) {
            if (available(owner, dog, action)) actions |= action.bit();
        }
        String mode = dog.isStayingAtPetBed() ? "stay" : dog.isOrderedToSit() ? "sit" : "follow";
        var status = Component.translatable("frenchie.frenchies.owner.status", label("mode." + mode),
                label("job." + job(dog)), coatLabel(dog.getVariant()));
        FrenchieNetworking.sendOwnerMenu(owner, new OwnerMenuPayload(dog.getUUID(), dog.getDisplayName(), status, actions));
    }

    private static Component coatLabel(FrenchieVariant coat) {
        return label("coat." + coat.name().toLowerCase(Locale.ROOT));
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
        var status = Component.translatable("frenchie.frenchies.owner.packed", coatLabel(pack.carriedCoat()));
        FrenchieNetworking.sendOwnerMenu(owner, new OwnerMenuPayload(id.get(), name, status, Action.PUT_DOWN.bit()));
        return true;
    }

    private static String job(FrenchieEntity dog) {
        if (dog.isGoingHome()) return "home";
        if (dog.isDelivering()) return "delivery";
        if (dog.isDeathTracking()) return "tracking";
        if (dog.explorerOutfit() != ExplorerOutfit.NONE) return "exploring";
        if (dog.exerciseWheel() != null) return "wheel";
        if (dog.agility().isActive()) return "agility";
        if (dog.hasToyJob()) return "fetch";
        if (dog.delivery().hasParcel()) return "parcel";
        if (dog.logistics().assigned()) return dog.logistics().paused() ? "paused" : "logistics";
        return "idle";
    }

    private static boolean available(ServerPlayer owner, FrenchieEntity dog, Action action) {
        boolean free = !dog.hasCompanionJob() && !dog.hasToyJob() && !dog.agility().isActive()
                && !dog.delivery().hasParcel() && !dog.isPassenger();
        return switch (action) {
            case PUT_DOWN -> false;
            case BRINDLE -> dog.getVariant() != FrenchieVariant.BRINDLE;
            case FAWN -> dog.getVariant() != FrenchieVariant.FAWN;
            case FOLLOW, SIT, SEND_PACKAGE -> free;
            case STAY -> dog.canDismissToBed(owner);
            case CARRY -> FrontpackEvents.canCarry(owner, dog);
            case OPEN_BACKPACK, REMOVE_BACKPACK -> dog.backpack().available();
            case PAUSE_JOB -> dog.logistics().active();
            case RESUME_JOB -> free && dog.logistics().assigned() && dog.logistics().paused();
            case CANCEL_JOB -> dog.hasCompanionJob() || dog.hasToyJob() || dog.agility().isActive()
                    || dog.delivery().hasParcel() || dog.logistics().assigned();
        };
    }

    public static boolean perform(ServerPlayer owner, FrenchieEntity dog, Action action) {
        if (!canAccess(owner, dog) || !available(owner, dog, action)) return false;
        switch (action) {
            case PUT_DOWN -> { return false; }
            case BRINDLE -> dog.setVariant(FrenchieVariant.BRINDLE);
            case FAWN -> dog.setVariant(FrenchieVariant.FAWN);
            case FOLLOW, SIT -> {
                dog.interruptPlay();
                dog.setFrenchieSleeping(false);
                if (action == Action.SIT) dog.sitDown();
                else dog.standUp();
            }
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
            case CANCEL_JOB -> {
                if (dog.delivery().hasParcel() || dog.isGoingHome()) {
                    dog.delivery().collect(owner, InteractionHand.MAIN_HAND);
                } else if (dog.logistics().active() || dog.logistics().assigned() && !dog.hasCompanionJob()
                        && !dog.hasToyJob() && !dog.agility().isActive()) {
                    return dog.logistics().clear(owner);
                } else {
                    dog.stopOwnerJob(owner);
                }
                dog.syncCompanionJob();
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
