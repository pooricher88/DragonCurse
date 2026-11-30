#version 150

// Інтерфейс Сліпого: чорні блоки з білою облямівкою, предмети — лише силуети.
// Пікселі світу мають альфу 0 (їх уже обробив прохід світу) — їх лишаємо як є.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

float L(vec2 uv) {
    vec4 c = texture(DiffuseSampler, uv);
    return c.a > 0.5 ? dot(c.rgb, vec3(0.299, 0.587, 0.114)) : 0.0;
}

void main() {
    vec4 c = texture(DiffuseSampler, texCoord);
    if (c.a <= 0.5) {
        fragColor = vec4(c.rgb, 1.0);
        return;
    }
    vec2 ox = vec2(oneTexel.x, 0.0);
    vec2 oy = vec2(0.0, oneTexel.y);
    float tl = L(texCoord - ox + oy), t = L(texCoord + oy), tr = L(texCoord + ox + oy);
    float l = L(texCoord - ox), r = L(texCoord + ox);
    float bl = L(texCoord - ox - oy), b = L(texCoord - oy), br = L(texCoord + ox - oy);
    float gx = (tr + 2.0 * r + br) - (tl + 2.0 * l + bl);
    float gy = (tl + 2.0 * t + tr) - (bl + 2.0 * b + br);
    float e = step(0.35, length(vec2(gx, gy)));
    fragColor = vec4(e, e, e, 1.0);
}
