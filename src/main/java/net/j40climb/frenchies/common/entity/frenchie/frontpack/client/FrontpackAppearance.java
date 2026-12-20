package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

import net.j40climb.frenchies.common.entity.frenchie.CompanionNbt;

import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackAttachments;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackData;
import net.j40climb.frenchies.common.entity.frenchie.frontpack.FrontpackEquipment;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.j40climb.frenchies.common.entity.frenchie.AdventureOutfit;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieStatusIcon;
import net.j40climb.frenchies.common.entity.frenchie.FrenchieVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Snapshot used by the pack layer, its model, and the carried dog's status label. */
public record FrontpackAppearance(@Nullable FrenchieVariant coat, @Nullable Integer tint,
                                 @Nullable Float alertYaw, @Nullable Component label, AdventureOutfit headwear,
                                 boolean flying, boolean inNether) {
    private static final Map<LivingEntity, Flight> RECENT_FLIGHT = new WeakHashMap<>();

    public static void extract(LivingEntity avatar, AvatarRenderState state) {
        var worn = FrontpackEquipment.wornBy(avatar);
        if (worn.isEmpty()) {
            FrontpackRenderData.set(state, null);
            RECENT_FLIGHT.remove(avatar);
            return;
        }
        var data = FrontpackAttachments.packOrNull(avatar);
        var warning = FrontpackAttachments.warningOrNull(avatar);
        boolean alert = warning != null && warning.visible(avatar.level().getGameTime());
        Float yaw = alert ? Math.clamp(Mth.wrapDegrees(warning.bearing() - state.bodyRot), -60F, 60F) : null;
        AdventureOutfit headwear = headwear(avatar, data);
        Flight flight = RECENT_FLIGHT.get(avatar);
        FrontpackRenderData.set(state, new FrontpackAppearance(data == null ? null : data.carriedCoat(),
                FrontpackTint.dyedFabric(worn), yaw, statusLabel(data, state, alert),
                headwear, flight != null && flight.lastTick == avatar.tickCount,
                avatar.level().dimension() == Level.NETHER));
    }

    public static AdventureOutfit headwear(LivingEntity avatar, @Nullable FrontpackData data) {
        if (data == null || !outfitsEnabled(data)) {
            RECENT_FLIGHT.remove(avatar);
            return AdventureOutfit.NONE;
        }
        if (AdventureOutfit.deepWater(avatar, 2)) {
            RECENT_FLIGHT.remove(avatar);
            return AdventureOutfit.SCUBA;
        }
        if (flight(avatar, data) != null) return AdventureOutfit.AVIATOR;
        if (avatar.level().dimension() == Level.NETHER) return AdventureOutfit.NETHER;
        if (avatar.level().dimension() == Level.END) return AdventureOutfit.ASTRONAUT;
        return AdventureOutfit.NONE;
    }

    private static boolean outfitsEnabled(FrontpackData data) {
        if (!data.hasCarriedFrenchie()) return false;
        //? if >=26.1 {
        return data.frenchieNBT().getBooleanOr("AutomaticAdventureOutfits", true);
        //?} else {
        /*return !data.frenchieNBT().contains("AutomaticAdventureOutfits")
                || data.frenchieNBT().getBoolean("AutomaticAdventureOutfits");
        *///?}
    }

    private static @Nullable Flight flight(LivingEntity avatar, FrontpackData data) {
        Flight flight = RECENT_FLIGHT.get(avatar);
        if (avatar.isFallFlying() || AdventureOutfit.isGhastFlying(avatar.getVehicle())) {
            if (flight == null || flight.pickup != data.pickupTimestamp()) {
                flight = new Flight(data.pickupTimestamp());
                RECENT_FLIGHT.put(avatar, flight);
            }
            flight.lastTick = avatar.tickCount;
        }
        if (flight != null && flight.pickup == data.pickupTimestamp() && avatar.tickCount - flight.lastTick < 50) return flight;
        RECENT_FLIGHT.remove(avatar);
        return null;
    }

    private static final class Flight {
        private final long pickup;
        private int lastTick;

        private Flight(long pickup) { this.pickup = pickup; }
    }

    private static @Nullable Component statusLabel(@Nullable FrontpackData pack, AvatarRenderState state, boolean alert) {
        if (pack == null || !pack.hasCarriedFrenchie() || state.isInvisible || !Minecraft.renderNames()) return null;
        var appearance = pack.frenchieNBT();
        FrenchieStatusIcon icon;
        if (alert) icon = FrenchieStatusIcon.CREEPER;
        else if (appearance.contains("FrenchieParcel")) icon = FrenchieStatusIcon.PARCEL;
        else if (appearance.contains("FrenchieDeathTrail")) icon = FrenchieStatusIcon.COMPASS;
        else return null;
        //? if >=26.1 {
        return icon.label(appearance.read("CustomName", ComponentSerialization.CODEC).orElse(null));
        //?} else {
        /*return icon.label(CompanionNbt.customName(appearance, state.player.registryAccess()).orElse(null));
        *///?}
    }

    //? if >=26.1 {
    public static void drawLabel(AvatarRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var pack = FrontpackRenderData.get(state);
        if (pack == null || pack.label == null || state.distanceToCameraSq >= 4096) return;
        var attachment = Vec3.directionFromRotation(0, state.bodyRot).scale(0.46).add(0, state.eyeHeight - 0.65, 0);
        collector.submitNameTag(pose, attachment, 0, pack.label, !state.isDiscrete,
                //? if <26.3 {
                state.lightCoords, state.distanceToCameraSq, camera);
                //?} else {
                /*state.lightCoords, camera);
                *///?}
    }
    //?} else {
    /*public static void drawLabel(AvatarRenderState state, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        var pack = state.appearance;
        var mc = Minecraft.getInstance();
        if (pack == null || pack.label == null || mc.getEntityRenderDispatcher().distanceToSqr(state.player) >= 4096) return;
        var offset = Vec3.directionFromRotation(0, state.bodyRot).scale(0.46).add(0, state.player.getEyeHeight() - 0.65, 0);
        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);
        float x = -mc.font.width(pack.label) / 2F;
        mc.font.drawInBatch(pack.label, x, 0, -1, false, pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
    *///?}
}
