#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 surfaceNormal;
in vec3 viewPosition;
in float reflectance;
in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0);
    if (color.a < 0.1) {
        discard;
    }
    color *= vertexColor * ColorModulator;
    // Rust metal albedo is almost black: its readable surface comes from reflected
    // environment light. Preserve the material coefficient passed by the renderer;
    // modulate the reflected light by the same world lightmap as the diffuse light.
    vec3 n = normalize(surfaceNormal);
    vec3 v = normalize(-viewPosition);
    float highlight = pow(max(dot(n, normalize(normalize(Light0_Direction) + v)), 0.0), 24.0)
                    + pow(max(dot(n, normalize(normalize(Light1_Direction) + v)), 0.0), 24.0);
    vec3 reflected = vec3(0.12, 0.14, 0.16) * (0.55 + 0.45 * (n.y * 0.5 + 0.5));
    color.rgb += reflectance * (reflected + vec3(0.30) * highlight) * ColorModulator.rgb;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
