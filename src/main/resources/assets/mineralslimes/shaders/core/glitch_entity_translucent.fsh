#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float GameTime;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
in vec3 vPos;

out vec4 fragColor;

const float ZONES = 16.0;
const float SCROLL_SPEED = 2.5;
const vec3  CYAN = vec3(0.45, 1.00, 1.00);
const float GLOW = 0.5;
const float ALPHA_MULT = 0.90;

void main() {
    vec4 texColor = texture(Sampler0, texCoord0);
    if (texColor.a < 0.1) {
        discard;
    }
    vec4 color = texColor * vertexColor * ColorModulator;

    float zoneId = floor(vPos.y * ZONES - GameTime * SCROLL_SPEED * 1000.0);
    float parity = step(0.5, mod(zoneId, 2.0));

    color.rgb = mix(color.rgb, CYAN, parity);
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color.rgb *= mix(lightMapColor.rgb, vec3(1.0), GLOW);
    color.a *= ALPHA_MULT;

    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}