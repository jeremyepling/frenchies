package net.j40climb.frenchies.common.entity.frenchie.client;

import net.j40climb.frenchies.common.entity.frenchie.FrenchieEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

import java.util.HashSet;
import java.util.Set;

/** Terrain-rendering light sources owned by one client level. */
public final class MiningLight {
    public interface View {
        MiningLight frenchies$miningLight();
    }

    private record Emitter(BlockPos position, int light) {}

    // Chunk workers read immutable snapshots. Only the client tick publishes them.
    private volatile Set<Emitter> emitters = Set.of();

    public void tick(ClientLevel level) {
        Set<Emitter> current = new HashSet<>();
        for (var entity : level.entitiesForRendering()) {
            if (entity instanceof FrenchieEntity dog && !dog.isInvisible()) {
                int light = dog.miningLightLevel();
                if (light > 0) current.add(new Emitter(BlockPos.containing(dog.getEyePosition()), light));
            }
        }
        Set<Emitter> previous = emitters;
        if (previous.equals(current)) return;
        emitters = Set.copyOf(current);

        Set<SectionPos> dirty = new HashSet<>();
        for (Emitter source : previous) {
            if (!current.contains(source)) dirty.add(SectionPos.of(source.position()));
        }
        for (Emitter source : current) {
            if (!previous.contains(source)) dirty.add(SectionPos.of(source.position()));
        }
        for (SectionPos section : dirty) {
            level.setSectionDirtyWithNeighbors(section.x(), section.y(), section.z());
        }
    }

    public int brightness(BlockPos sample, int vanilla) {
        int blockLight = vanilla;
        for (Emitter source : emitters) {
            BlockPos position = source.position();
            int distance = Math.abs(position.getX() - sample.getX()) + Math.abs(position.getY() - sample.getY())
                    + Math.abs(position.getZ() - sample.getZ());
            blockLight = Math.max(blockLight, source.light() - distance);
        }
        return blockLight;
    }
}
