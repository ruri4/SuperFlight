package one.ruri.superflight.client.render;

import one.ruri.superflight.client.theme.Theme;
import one.ruri.superflight.config.client.CockpitSettings;
import one.ruri.superflight.config.client.TrailSettings;

/** Reads meteor volume shape, aura, aberration, and flame color settings. */
public final class MeteorShape {
    private MeteorShape() {}

    public static float holeRadius() {
        return CockpitSettings.HOLE_RADIUS.get().floatValue();
    }

    public static float holeFeather() {
        return CockpitSettings.HOLE_FEATHER.get().floatValue();
    }

    public static float holeMin() {
        return CockpitSettings.HOLE_MIN.get().floatValue();
    }

    static float sphereRadius() {
        return CockpitSettings.HOLE_SPHERE_RADIUS.get().floatValue();
    }

    static float sphereFeather() {
        return CockpitSettings.HOLE_SPHERE_FEATHER.get().floatValue();
    }

    static float sphereMin() {
        return CockpitSettings.HOLE_SPHERE_MIN.get().floatValue();
    }

    static float sphereAmount() {
        return CockpitSettings.HOLE_SPHERE_ENABLED.get() ? 1.0F : 0.0F;
    }

    static float auraSize() {
        return TrailSettings.AURA_SIZE.get().floatValue();
    }

    static float auraDensity() {
        return TrailSettings.AURA_DENSITY.get().floatValue();
    }

    static float tailSharpness() {
        return TrailSettings.TAIL_SHARPNESS.get().floatValue();
    }

    static float trailLength() {
        return TrailSettings.TAIL_LENGTH.get().floatValue();
    }

    static float aberration() {
        return TrailSettings.ABERRATION.get().floatValue();
    }

    static float grain() {
        return TrailSettings.GRAIN.get().floatValue();
    }

    private static float blueFlame() {
        return TrailSettings.BLUE_FLAME.get() ? 1.0F : 0.0F;
    }

    static float blueFlameR() {
        return Theme.r();
    }

    static float blueFlameG() {
        return Theme.g();
    }

    static float blueFlameB() {
        return Theme.b();
    }
}
