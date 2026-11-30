#version 150

// Зір Сліпого: білі контури на чорному тлі, лише на відстані Range блоків.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform float Range;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const float NEAR = 0.05;
const float FAR = 512.0;

float linDepth(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    float z = d * 2.0 - 1.0;
    return (2.0 * NEAR * FAR) / (FAR + NEAR - z * (FAR - NEAR));
}

float lum(vec2 uv) {
    return dot(texture(DiffuseSampler, uv).rgb, vec3(0.299, 0.587, 0.114));
}

void main() {
    float dc = linDepth(texCoord);
    if (dc > Range) {
        fragColor = vec4(0.0, 0.0, 0.0, 0.0);
        return;
    }
    vec2 ox = vec2(oneTexel.x, 0.0);
    vec2 oy = vec2(0.0, oneTexel.y);
    float dl = linDepth(texCoord - ox);
    float dr = linDepth(texCoord + ox);
    float du = linDepth(texCoord + oy);
    float dd = linDepth(texCoord - oy);

    // силуети: різкий стрибок глибини
    float jump = max(max(abs(dl - dc), abs(dr - dc)), max(abs(du - dc), abs(dd - dc))) / dc;
    float sil = step(0.05, jump);

    // ребра: друга похідна оберненої глибини (на рівній площині вона ~0)
    float wc = 1.0 / dc;
    float wl = 1.0 / dl, wr = 1.0 / dr, wu = 1.0 / du, wd = 1.0 / dd;
    float lap = abs(wl + wr - 2.0 * wc) + abs(wu + wd - 2.0 * wc);
    float grad = abs(wr - wl) + abs(wu - wd);
    float crease = step(0.15 * grad + 0.00015 * wc, lap);

    // ледь помітні підказки від освітлення граней (не текстури)
    float gx = lum(texCoord + ox) - lum(texCoord - ox);
    float gy = lum(texCoord + oy) - lum(texCoord - oy);
    float hint = clamp(length(vec2(gx, gy)) * 1.2 - 0.25, 0.0, 1.0) * 0.25;

    float edge = max(max(sil, crease), hint);
    float fade = 1.0 - smoothstep(Range * 0.55, Range, dc);
    float v = edge * fade;
    // альфа 0 позначає «це світ» — так прохід інтерфейсу відрізняє світ від GUI
    fragColor = vec4(v, v, v, 0.0);
}
