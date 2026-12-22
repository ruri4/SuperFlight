#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform RawMeteorParams {
    vec4 P0;  // x=uTime, y=uIntensity, z=uFlow, w=uWhiten
    vec4 P1;  // xyz=uFlameTint, w=uCone
    vec4 P2;  // x=uDensityMul, y=uDisk, z=uSeed, w=uTailSharpness
    vec4 P3;  // x=uHoleRadius, y=uHoleFeather, z=uHoleMin, w=uFirstPerson
    vec4 P4;  // xyz=uSphereCentre, w=uSphereRadius
    vec4 P5;  // x=uSphereFeather, y=uSphereMin, z=uSphereStrength, w=uTanHalfFov
    vec4 P6;  // xyz=uCamPos, w=uAspect
    vec4 P7;  // xyz=uCamRight, w=uLength
    vec4 P8;  // xyz=uCamUp, w=uRadius
    vec4 P9;  // xyz=uCamForward, w=0
    vec4 P10; // xyz=uHead, w=0
    vec4 P11; // xyz=uAxis, w=0
};

#define uTime P0.x
#define uIntensity P0.y
#define uFlow P0.z
#define uWhiten P0.w
#define uFlameTint P1.xyz
#define uCone P1.w
#define uDensityMul P2.x
#define uDisk P2.y
#define uSeed P2.z
#define uTailSharpness P2.w
#define uHoleRadius P3.x
#define uHoleFeather P3.y
#define uHoleMin P3.z
#define uFirstPerson P3.w
#define uSphereCentre P4.xyz
#define uSphereRadius P4.w
#define uSphereFeather P5.x
#define uSphereMin P5.y
#define uSphereStrength P5.z
#define uTanHalfFov P5.w
#define uCamPos P6.xyz
#define uAspect P6.w
#define uCamRight P7.xyz
#define uLength P7.w
#define uCamUp P8.xyz
#define uRadius P8.w
#define uCamForward P9.xyz
#define uHead P10.xyz
#define uAxis P11.xyz

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.1, 0.2, 0.3));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float vnoise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i + vec3(0, 0, 0)), hash(i + vec3(1, 0, 0)), f.x),
                   mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
                   mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float total = 0.0;
    float amp = 0.55;
    for (int i = 0; i < 3; i++) {
        total += vnoise(p) * amp;
        p *= 2.03;
        amp *= 0.5;
    }
    return total;
}

// Teardrop for the meteor, straight cone for the condensation cloud.
float envelope(float axial, float cone) {
    if (axial < 0.0 || axial > 1.0) return 0.0;
    float head = smoothstep(0.0, 0.05, axial);
    // The tail exponent is the shape of the needle: a low value bulges the trail out and ends
    // in a blunt stub, a high value keeps the body fat and then collapses into a point.
    float teardrop = head * pow(1.0 - axial, uTailSharpness);
    float conical = smoothstep(0.0, 0.03, axial) * pow(axial, 0.85);
    return mix(teardrop, conical, cone);
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rayDir = normalize(uCamForward
            + uCamRight * (ndc.x * uTanHalfFov * uAspect)
            + uCamUp * (ndc.y * uTanHalfFov));

    vec3 centre = uHead - uAxis * (uLength * 0.45);
    float bound = uLength * 0.55 + uRadius * 2.0;
    vec3 toCentre = centre - uCamPos;
    float tMid = dot(toCentre, rayDir);
    float d2 = dot(toCentre, toCentre) - tMid * tMid;
    if (d2 > bound * bound) {
        fragColor = vec4(0.0);
        return;
    }
    float halfSpan = sqrt(max(bound * bound - d2, 0.0));
    float tStart = max(tMid - halfSpan, 0.0);
    float tEnd = tMid + halfSpan;

    vec3 helper = abs(uAxis.y) > 0.9 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
    vec3 b1 = normalize(cross(uAxis, helper));
    vec3 b2 = cross(uAxis, b1);

    const int STEPS = 56;
    float stepLen = (tEnd - tStart) / float(STEPS);
    float flow = uTime * uFlow;

    vec3 accum = vec3(0.0);

    for (int i = 0; i < STEPS; i++) {
        float t = tStart + stepLen * (float(i) + 0.5);
        vec3 p = uCamPos + rayDir * t;

        vec3 rel = p - uHead;
        float along = dot(rel, uAxis);
        float lateral = length(rel - uAxis * along);
        float axial = -along / uLength;

        float density;

        if (uDisk > 1.5) {
            // Condensation cone. The old shape was a slab 5.4 blocks across and 2.4 thick, which
            // reads as a sticker pasted on the aircraft: edge on there is nothing to see and
            // face on it is a perfect disc. This is a shell that opens backwards from the nose,
            // so the side view shows a cone with depth and the rear view shows a ring.
            if (axial < 0.0 || axial > 1.0) continue;

            float coneR = uRadius * pow(axial, 0.55);
            if (coneR <= 0.001) continue;

            float shellThick = max(coneR * 0.75, 0.36);
            float shell = 1.0 - smoothstep(0.0, shellThick, abs(lateral - coneR));
            // Hollow the axis out so the aircraft is framed, not buried.
            shell *= smoothstep(0.02, 0.32, lateral / max(coneR, 1e-4));
            if (shell <= 0.001) continue;

            // Thin at the nose, then full almost all the way back and cut off at the tail, so the
            // funnel stays wide enough to swallow the wings instead of pinching into a spike.
            float taper = smoothstep(0.0, 0.08, axial) * (1.0 - smoothstep(0.72, 1.0, axial));

            float ang = atan(dot(rel, b2), dot(rel, b1));
            float phase = axial * 2.6 - uTime * uFlow;
            float streak = fbm(vec3(cos(ang) * 2.4 + uSeed, sin(ang) * 2.4, phase))
                         * fbm(vec3(cos(ang) * 5.2, sin(ang) * 5.2 + uSeed, phase * 2.1));

            density = shell * taper * (0.50 + 1.05 * streak) * uDensityMul;
            density = smoothstep(0.02, 0.46, density);
        } else if (uDisk > 0.5) {
            // Condensation disk: a slab perpendicular to the flight direction whose contents
            // stream outwards from the centre; the rim is angle modulated so it is never a
            // perfect circle.
            float halfThick = uLength * 0.5;
            if (abs(along) > halfThick) continue;
            if (lateral > uRadius) continue;

            float r01 = lateral / max(uRadius, 1e-4);
            float ang = atan(dot(rel, b2), dot(rel, b1));

            float rimNoise = fbm(vec3(cos(ang) * 1.7 + uSeed, sin(ang) * 1.7, uSeed * 0.7));
            float rimScale = 0.80 + 0.34 * rimNoise;
            float rim = 1.0 - smoothstep(0.42 * rimScale, 1.02 * rimScale, r01);
            if (rim <= 0.001) continue;

            float slab = 1.0 - smoothstep(0.22, 1.0, abs(along) / max(halfThick, 1e-4));

            float phase = r01 - uTime * uFlow;
            float streak = fbm(vec3(cos(ang) * 3.0 + uSeed, sin(ang) * 3.0, phase * 2.4))
                         * fbm(vec3(cos(ang) * 6.5, sin(ang) * 6.5 + uSeed, phase * 5.0));

            density = rim * rim * slab * (0.55 + 1.15 * streak) * uDensityMul;
            density = smoothstep(0.03, 0.52, density);
        } else {
            if (axial < 0.0 || axial > 1.0) continue;

            float radius = uRadius * envelope(axial, uCone);
            if (radius <= 0.001) continue;
            if (lateral > radius) continue;

            float radial = 1.0 - lateral / radius;

            vec3 lc = vec3(dot(rel, b1), dot(rel, b2), along);
            vec3 q = vec3(lc.x * 2.6, lc.y * 2.6, lc.z * 0.55 + flow);
            float warp = fbm(q * 0.7);
            vec3 warped = q + vec3(warp * 1.3);
            float streak = fbm(warped * 1.25) * fbm(warped * vec3(2.6, 2.6, 5.0));

            density = radial * radial * streak * 2.4 * uDensityMul;
            density *= smoothstep(0.0, 0.05, axial) * pow(1.0 - axial, 1.35);
            density = smoothstep(0.04, 0.52, density);
        }

        // Stage 3 only: a spherical window around the pilot's body. A screen space hole cannot do
        // this in third person - it would cut a disc out of whatever depth happened to sit behind
        // it, not out of the fire wrapped around the body. This tests the world position of the
        // sample instead, so the window is a real ball inside the volume and holds up from any
        // camera angle.
        if (uSphereStrength > 0.001) {
            float sd = length(p - uSphereCentre);
            float sph = smoothstep(uSphereRadius, uSphereRadius + uSphereFeather, sd);
            density *= mix(1.0, mix(uSphereMin, 1.0, sph), uSphereStrength);
        }

        // Cockpit window. In first person this volume wraps around the camera, so the densest
        // part of it sits exactly where the crosshair is. Instead of thinning the whole volume
        // (which throws away the tension) this carves one feathered hole out of the centre of
        // the screen: the fog still frames the view, it just stops covering it.
        float screenR = length((texCoord - 0.5) * vec2(uAspect, 1.0)) * 2.0;
        float hole = smoothstep(uHoleRadius, uHoleRadius + uHoleFeather, screenR);
        density *= mix(1.0, mix(uHoleMin, 1.0, hole), uFirstPerson);

        if (density <= 0.002) continue;

        float heat = clamp(density * 1.7, 0.0, 1.0);
        // Everything from the theme colour: dark rim, saturated body, then a hot core pulled
        // most of the way to white. Keeping that three step relationship is what lets an
        // arbitrary pick still read as fire.
        vec3 tint = uFlameTint;
        vec3 colour = mix(tint * 0.30, tint * 1.05, smoothstep(0.10, 0.55, heat));
        colour = mix(colour, mix(tint, vec3(1.0), 0.62), smoothstep(0.55, 0.86, heat));
        colour = mix(colour, mix(tint, vec3(1.0), 0.93), smoothstep(0.86, 1.0, heat));

        colour = mix(colour, vec3(0.88, 0.90, 0.94), uWhiten);

        accum += colour * density * stepLen;
    }

    accum *= uIntensity;
    fragColor = vec4(accum, 1.0);
}
