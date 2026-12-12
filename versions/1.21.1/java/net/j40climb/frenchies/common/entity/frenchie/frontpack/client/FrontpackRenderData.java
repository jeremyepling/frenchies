package net.j40climb.frenchies.common.entity.frenchie.frontpack.client;

final class FrontpackRenderData {
    static FrontpackAppearance get(AvatarRenderState state) { return state.appearance; }
    static void set(AvatarRenderState state, FrontpackAppearance appearance) { state.appearance = appearance; }
}
