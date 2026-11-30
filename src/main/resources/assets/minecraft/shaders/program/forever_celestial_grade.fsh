#version 150
uniform sampler2D DiffuseSampler;
uniform float Pulse;
uniform float Grade;
uniform float Cool;
uniform float Lens;
uniform vec2 OutSize;
uniform float Silhouette;
uniform float Eclipse;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    vec2 delta = uv - vec2(0.5);
    float radius = length(delta);
    uv += delta * radius * sin(radius * 28.0) * Pulse * 0.065;
    uv += delta * radius * Lens * 0.072;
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
    // Controlled highlight spill softens geometry edges without lifting the black floor.
    vec2 blurRadius = vec2(3.5) / OutSize;
    vec3 spill = max(vec3(0.0), texture(DiffuseSampler, uv + blurRadius).rgb - 0.39)
               + max(vec3(0.0), texture(DiffuseSampler, uv - blurRadius).rgb - 0.39)
               + max(vec3(0.0), texture(DiffuseSampler, uv + blurRadius * vec2(-1.0, 1.0)).rgb - 0.39)
               + max(vec3(0.0), texture(DiffuseSampler, uv + blurRadius * vec2(1.0, -1.0)).rgb - 0.39);
    vec3 amber = raw * vec3(1.09, 0.98, 0.91) * (1.0 - 0.39 * smoothstep(0.26, 0.72, radius));
    amber += spill * vec3(0.18, 0.13, 0.09);
    amber = mix(amber, raw * vec3(0.75, 0.91, 1.22) + spill * vec3(.06,.10,.20), Cool);
    vec3 streak = max(vec3(0.0), texture(DiffuseSampler, uv + vec2(0.018, 0)).rgb - .48)
                + max(vec3(0.0), texture(DiffuseSampler, uv - vec2(0.018, 0)).rgb - .48);
    amber += streak * Lens * vec3(.46,.29,.18);
    vec3 result = mix(mix(raw, amber, Grade), crimson + spill * 0.11, Silhouette);
    result = mix(result, vec3(value * 1.04, value * 1.06, value * 1.11) + spill * 0.10, Eclipse);
    float rays = pow(max(0.0, sin(atan(delta.y, delta.x) * 96.0 + radius * 7.0)), 18.0);
    result = mix(result, vec3(1.0 - value), pow(Pulse, 4.0) * 0.68);
    result += vec3(0.39, 0.13, 0.21) * rays * smoothstep(0.28, 0.73, radius) * Pulse;
    fragColor = vec4(result, 1.0);
}
