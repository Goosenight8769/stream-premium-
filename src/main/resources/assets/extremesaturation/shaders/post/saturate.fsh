#version 330
#extension GL_ARB_separate_shader_objects : require

// Extreme Saturation: pushes every color away from gray.
// One texture read and a few math ops per pixel, so it is very cheap.

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SaturationConfig {
    float Saturation;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    vec3 saturated = luma + (color - luma) * Saturation;
    fragColor = vec4(clamp(saturated, 0.0, 1.0), 1.0);
}
