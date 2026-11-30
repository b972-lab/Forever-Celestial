#version 150
uniform sampler2D DiffuseSampler;
uniform float Pulse;
uniform float Silhouette;
uniform float Eclipse;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    vec2 delta = uv - vec2(0.5);
    float radius = length(delta);
    uv += delta * radius * sin(radius * 28.0) * Pulse * 0.065;
    float shear = sin(floor(uv.y * 80.0) * 21.0) * pow(Pulse, 3.0) * 0.006;
    vec3 raw = texture(DiffuseSampler, clamp(uv + vec2(shear, 0.0), 0.0, 1.0)).rgb;
    raw.r = mix(raw.r, texture(DiffuseSampler, uv + delta * 0.017).r, Pulse);
    raw.b = mix(raw.b, texture(DiffuseSampler, uv - delta * 0.017).b, Pulse);
    float value = dot(raw, vec3(0.24, 0.67, 0.09));
    vec3 crimson = mix(vec3(0.009, 0.004, 0.012), vec3(0.65, 0.025, 0.075),
                       smoothstep(0.045, 0.42, value));
    float sky = smoothstep(0.008, 0.036, raw.b - raw.g) * (1.0 - smoothstep(0.15, 0.30, value));
    crimson = mix(crimson, vec3(0.37, 0.014, 0.043) * (1.35 - radius * 0.83), sky);
    crimson += vec3(0.42, 0.30, 0.17) * smoothstep(0.64, 0.92, value);
    vec3 result = mix(raw, crimson, Silhouette);
    result = mix(result, vec3(value * 1.08, value, value * 1.12), Eclipse);
    float rays = pow(max(0.0, sin(atan(delta.y, delta.x) * 96.0 + radius * 7.0)), 18.0);
    result = mix(result, vec3(1.0 - value), pow(Pulse, 4.0) * 0.68);
    result += vec3(0.39, 0.13, 0.21) * rays * smoothstep(0.28, 0.73, radius) * Pulse;
    fragColor = vec4(result, 1.0);
}
