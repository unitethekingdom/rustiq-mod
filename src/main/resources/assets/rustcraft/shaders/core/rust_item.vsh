#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

out vec3 surfaceNormal;
out vec3 viewPosition;
out float reflectance;
out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    vertexDistance = fog_distance(Position, FogShape);
    surfaceNormal = normalize(mat3(ModelViewMat) * Normal);
    viewPosition = (ModelViewMat * vec4(Position, 1.0)).xyz;
    reflectance = Color.a;
    // VADYM's entity path: skinned normals, two engine light directions and the
    // sampled block/sky lightmap. Skin tint remains a colour, not reflectance.
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, vec4(Color.rgb, 1.0));
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
