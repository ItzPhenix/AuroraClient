#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

vec3 grab(vec2 uv) {
    return texture(Sampler0, uv).rgb;
}

void main() {
    float r = vertexColor.r * 255.0;
    float bez = max(vertexColor.g * 255.0, 1.0);
    float chroma = vertexColor.b;
    float amt = vertexColor.a * bez;
    vec2 d = texCoord0;
    vec2 q = vec2(r) - d;
    float inside;
    vec2 inw;
    if (q.x > 0.0 && q.y > 0.0) {
        float l = length(q);
        inside = r - l;
        inw = l > 0.0001 ? q / l : vec2(0.7071);
    } else if (d.x < d.y) {
        inside = d.x;
        inw = vec2(1.0, 0.0);
    } else {
        inside = d.y;
        inw = vec2(0.0, 1.0);
    }
    float cov = clamp(inside + 0.5, 0.0, 1.0);
    if (cov <= 0.0) {
        discard;
    }
    float t = clamp(1.0 - inside / bez, 0.0, 1.0);
    float m = t * t * (3.0 - 2.0 * t) * t;
    vec2 s = vec2(dFdx(d.x) < 0.0 ? -1.0 : 1.0, dFdy(d.y) < 0.0 ? -1.0 : 1.0);
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy / size;
    vec2 o = inw * s * m * amt / size;
    vec3 col = vec3(grab(uv + o).r, grab(uv + o * (1.0 - 0.015 * chroma)).g, grab(uv + o * (1.0 - 0.03 * chroma)).b);
    float lum = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(lum), col, 1.08) * 0.96;
    fragColor = vec4(clamp(col, 0.0, 1.0), cov);
}
