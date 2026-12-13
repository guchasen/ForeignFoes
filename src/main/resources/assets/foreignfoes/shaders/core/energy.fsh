#version 150

in vec4 tint;
in vec2 flow;
out vec4 fragColor;

void main() {
    // Negative V is reserved for solid markings. The CPU scrolls U along each strip.
    vec4 result = tint;
    if (flow.y >= 0.0) {
        vec2 cell = floor(flow * vec2(32.0, 16.0)) / vec2(32.0, 16.0);
        float spine = 0.5 + 0.12 * sin(cell.x * 11.0) + 0.06 * cos(cell.x * 23.0);
        float filaments = 1.0 - smoothstep(0.015, 0.14, abs(cell.y - spine));
        float spark = pow(0.5 + 0.5 * cos(6.283185 * (cell.x + cell.y * 0.28)), 6.0);
        result.rgb = mix(tint.rgb, vec3(1.0, 0.98, 0.84), 0.48 * filaments + 0.34 * spark);
        result.a *= smoothstep(0.0, 0.2, min(flow.y, 1.0 - flow.y)) * (0.72 + 0.28 * spark);
    }
    fragColor = result;
}
