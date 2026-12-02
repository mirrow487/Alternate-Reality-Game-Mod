#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

// Room atmosphere: monitor glow bleeding into the dark, slight lens colour
// fringing, a cold analog grade, film grain and a vignette.

uniform sampler2D InSampler;
uniform sampler2D ParamsSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(443.897, 441.423));
    p += dot(p, p.yx + 19.19);
    return fract((p.x + p.y) * p.x);
}

void main() {
    vec4 p0 = texelFetch(ParamsSampler, ivec2(0, 0), 0);
    vec4 p1 = texelFetch(ParamsSampler, ivec2(1, 0), 0);
    float atm = p0.r;      // overall strength
    float seed = p0.b;     // changes every frame
    float glow = p1.r;     // how close the nearest playing screen is

    vec2 uv = texCoord;
    vec2 fromCentre = uv - 0.5;

    // lens colour fringing, stronger toward the edges
    vec2 ca = fromCentre * 0.004 * atm;
    vec3 col;
    col.r = texture(InSampler, uv + ca).r;
    col.g = texture(InSampler, uv).g;
    col.b = texture(InSampler, uv - ca).b;

    // glow: bright things (the CRT) bleed light into their surroundings
    vec3 bloom = vec3(0.0);
    vec2 texel = 1.0 / OutSize;
    float total = 0.0;
    for (int ring = 1; ring <= 3; ring++) {
        float radius = float(ring) * 9.0;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.785398 + float(ring) * 0.39;
            vec2 o = vec2(cos(a), sin(a)) * radius * texel;
            vec3 s = texture(InSampler, uv + o).rgb;
            float w = 1.0 / float(ring);
            bloom += max(s - 0.55, 0.0) * w;
            total += w;
        }
    }
    bloom /= total;
    col += bloom * (0.9 + glow * 1.4) * atm * vec3(0.85, 0.95, 1.05);

    // cold, slightly washed-out analog grade
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 graded = mix(col, vec3(luma), 0.22 * atm);
    graded *= mix(vec3(1.0), vec3(0.92, 1.0, 1.04), atm);
    graded = mix(graded, graded * graded * (3.0 - 2.0 * graded), 0.25 * atm);  // gentle contrast
    graded += vec3(0.012, 0.014, 0.02) * atm;                                   // lifted blacks

    // grain
    float grain = hash(uv * OutSize + seed * 917.0 + GameTime * 3000.0) - 0.5;
    graded += grain * 0.07 * atm;

    // vignette
    float v = dot(fromCentre, fromCentre);
    graded *= 1.0 - v * 1.1 * atm;

    fragColor = vec4(clamp(graded, 0.0, 1.0), 1.0);
}
