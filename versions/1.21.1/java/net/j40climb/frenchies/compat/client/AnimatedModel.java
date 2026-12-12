package net.j40climb.frenchies.compat.client;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;

/** Binds shared animation definitions to the older hierarchical-model animation API. */
public abstract class AnimatedModel<T extends Entity> extends HierarchicalModel<T> {
    private final ModelPart root;
    protected AnimatedModel(ModelPart root) { this.root = root; }
    @Override public ModelPart root() { return root; }
    protected BoundAnimation bind(AnimationDefinition animation) { return new BoundAnimation(animation); }

    protected class BoundAnimation {
        private final AnimationDefinition animation;
        BoundAnimation(AnimationDefinition animation) { this.animation = animation; }
        public void apply(AnimationState state, float age, float speed) { animate(state, animation, age, speed); }
        public void applyStatic() { AnimatedModel.this.applyStatic(animation); }
        public void applyWalk(float position, float strength, float speed, float scale) {
            animateWalk(animation, position, strength, speed, scale);
        }
    }
}
