#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float Hue;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (color.a < 0.004) {
        discard;
    }
    float high = max(color.r, max(color.g, color.b));
    float low = min(color.r, min(color.g, color.b));
    vec3 pure = clamp(abs(fract(vec3(Hue) + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    fragColor = vec4(mix(vec3(low), vec3(high), pure), color.a) * ColorModulator;
}
