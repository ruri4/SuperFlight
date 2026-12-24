package one.ruri.superflight.client.render;

import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.config.ConfigSpec;

/** Reads meteor volume shape, aura, aberration, and flame color settings. */
public final class MeteorShape {
    private MeteorShape() {}

    static boolean effectEnabled(ConfigSpec.BooleanValue value, boolean fallback) {
        return !FxConfig.SPEC.isLoaded() || value.get();
    }

    public static float holeRadius() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_RADIUS.get().floatValue() : 0.34F;
    }

    public static float holeFeather() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_FEATHER.get().floatValue() : 0.36F;
    }

    public static float holeMin() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_MIN.get().floatValue() : 0.15F;
    }

    static float sphereRadius() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_RADIUS.get().floatValue() : 1.45F;
    }

    static float sphereFeather() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_FEATHER.get().floatValue() : 0.25F;
    }

    static float sphereMin() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_MIN.get().floatValue() : 0.3F;
    }

    static float sphereAmount() {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0F;
        } else {
            return FxConfig.HOLE_SPHERE_ENABLED.get() ? 1.0F : 0.0F;
        }
    }

    static float auraSize() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.AURA_SIZE.get().floatValue() : 1.0F;
    }

    static float auraDensity() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.AURA_DENSITY.get().floatValue() : 1.0F;
    }

    static float tailSharpness() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.TAIL_SHARPNESS.get().floatValue() : 4.2F;
    }

    static float trailLength() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.TAIL_LENGTH.get().floatValue() : 1.15F;
    }

    static float aberration() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.ABERRATION.get().floatValue() : 1.0F;
    }

    static float grain() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.GRAIN.get().floatValue() : 0.05F;
    }

    private static float blueFlame() {
        return FxConfig.SPEC.isLoaded() && FxConfig.BLUE_FLAME.get() ? 1.0F : 0.0F;
    }

    static float blueFlameR() {
        return FxTheme.r();
    }

    static float blueFlameG() {
        return FxTheme.g();
    }

    static float blueFlameB() {
        return FxTheme.b();
    }
}
