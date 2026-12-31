#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 texCoord0;

uniform vec2 UVStart;
uniform vec2 UVEnd;
uniform float Mask[81];
uniform float HueShift;

out vec4 fragColor;

vec3 shiftHue(vec3 rgb) {
    float high = max(rgb.r, max(rgb.g, rgb.b));
    float low = min(rgb.r, min(rgb.g, rgb.b));
    float chroma = high - low;
    if (chroma == 0.0) return rgb;

    float hue;
    if (high == rgb.r) {
        hue = (rgb.g - rgb.b) / chroma;
    } else if (high == rgb.g) {
        hue = (rgb.b - rgb.r) / chroma + 2.0;
    } else {
        hue = (rgb.r - rgb.g) / chroma + 4.0;
    }

    hue = fract(hue / 6.0 + HueShift);
    vec3 wave = abs(fract(vec3(hue) + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return low + chroma * clamp(wave - 1.0, 0.0, 1.0);
}

void main() {
    vec4 color = texture(Sampler0, texCoord0);
    if (color.a == 0.0) discard;

    vec2 localUV = (texCoord0 - UVStart) / (UVEnd - UVStart);
    vec2 scaledUV = localUV * 9.0;

    int ix = min(int(scaledUV.x), 8);
    int iy = min(int(scaledUV.y), 8);

    int index = iy * 9 + ix;

    if (Mask[index] == 1.0) {
        discard;
    }

    if (HueShift != 0.0) {
        color.rgb = shiftHue(color.rgb);
    }
    fragColor = color * ColorModulator;
}
