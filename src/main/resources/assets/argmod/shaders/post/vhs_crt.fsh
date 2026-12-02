#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

// When zoomed into the computer: the whole view becomes the tube. Barrel
// distortion, rounded black corners, scanlines, an RGB shadow mask, a rolling
// band and a faint flicker. Strength follows the zoom.

uniform sampler2D InSampler;
uniform sampler2D ParamsSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 p0 = texelFetch(ParamsSampler, ivec2(0, 0), 0);
    float crt = p0.g;
    if (crt < 0.002) {
        fragColor = vec4(texture(InSampler, texCoord).rgb, 1.0);
        return;
    }
    float time = GameTime * 1200.0;  // seconds

    // barrel distortion
    vec2 c = texCoord * 2.0 - 1.0;
    float k = 0.11 * crt;
    c *= 1.0 + k * dot(c, c);
    c *= 1.0 - k * 0.5;
    vec2 uv = c * 0.5 + 0.5;

    // rounded corners outside the tube
    float r = 0.08;
    float d = length(max(abs(c) - (1.0 - r), 0.0)) - r;
    float outside = smoothstep(0.0, 0.01, d);

    vec3 col = texture(InSampler, clamp(uv, 0.0, 1.0)).rgb;

    // scanlines (in output pixels, so they stay crisp at any resolution)
    float line = sin(uv.y * OutSize.y * 1.5708) * 0.5 + 0.5;
    col *= mix(1.0, 0.82 + 0.18 * line, crt);

    // shadow mask
    int column = int(gl_FragCoord.x) % 3;
    vec3 mask = column == 0 ? vec3(1.06, 0.97, 0.97) : column == 1 ? vec3(0.97, 1.06, 0.97) : vec3(0.97, 0.97, 1.06);
    col *= mix(vec3(1.0), mask, crt);

    // rolling band + flicker
    float band = smoothstep(0.08, 0.0, abs(fract(uv.y - time * 0.07) - 0.5));
    col += band * 0.035 * crt;
    col *= 1.0 + sin(time * 50.0) * 0.012 * crt;

    // darker toward the tube edge
    col *= 1.0 - dot(c, c) * 0.18 * crt;

    col = mix(col, vec3(0.0), outside * crt);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
