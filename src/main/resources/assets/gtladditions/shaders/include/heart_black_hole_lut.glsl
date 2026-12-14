/*
 * Adapted from Eric Bruneton's black_hole/functions.glsl and model.glsl at
 * e72b3f293409893a6fa25528b29572c96fc57f57.
 * Copyright (c) 2020 Eric Bruneton. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 * 1. Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 * 3. Neither the name of the copyright holder nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */

const float HEART_CRITICAL_ENERGY_SQUARED = 4.0 / 27.0;

struct HeartRayTrace {
    bool absorbed;
    vec3 escapedDirection;
};

vec2 heartLookupUv(vec2 coordinate, ivec2 size) {
    return (0.5 + clamp(coordinate, 0.0, 1.0) * (vec2(size) - 1.0)) / vec2(size);
}

float heartApsisInverseRadius(float energySquared) {
    float x = clamp(2.0 * energySquared / HEART_CRITICAL_ENERGY_SQUARED - 1.0, -1.0, 1.0);
    return 1.0 / 3.0 + 2.0 / 3.0 * sin(asin(x) / 3.0);
}

float heartDeflectionCoordinate(float energySquared) {
    float ratio = energySquared < HEART_CRITICAL_ENERGY_SQUARED
        ? energySquared / HEART_CRITICAL_ENERGY_SQUARED
        : HEART_CRITICAL_ENERGY_SQUARED / energySquared;
    // A critical ray maps to a texture edge. Keep its coordinate finite.
    float offset = sqrt(-log(max(1.0 - ratio, 1e-7)) / 50.0);
    return energySquared < HEART_CRITICAL_ENERGY_SQUARED ? 0.5 - offset : 0.5 + offset;
}

float heartDeflectionRadiusCoordinate(float energySquared, float inverseRadius) {
    if (energySquared >= HEART_CRITICAL_ENERGY_SQUARED) {
        float offset = sign(inverseRadius - 2.0 / 3.0) * sqrt(abs(inverseRadius - 2.0 / 3.0));
        return (sqrt(2.0 / 3.0) + offset) / (sqrt(2.0 / 3.0) + sqrt(1.0 / 3.0));
    }
    float apsis = max(heartApsisInverseRadius(energySquared), 1e-7);
    return 1.0 - sqrt(max(1.0 - inverseRadius / apsis, 0.0));
}

float heartLookupDeflection(float energySquared, float inverseRadius, out float apsisDeflection) {
    float column = heartDeflectionCoordinate(energySquared);
    ivec2 size = textureSize(RayDeflectionSampler, 0);
    apsisDeflection = textureLod(RayDeflectionSampler, heartLookupUv(vec2(column, 1.0), size), 0.0).r;
    float row = heartDeflectionRadiusCoordinate(energySquared, inverseRadius);
    return textureLod(RayDeflectionSampler, heartLookupUv(vec2(column, row), size), 0.0).r;
}

HeartRayTrace traceHeartRay(vec3 origin, vec3 direction) {
    float radius = length(origin);
    if (radius <= 1.0001) return HeartRayTrace(true, direction);
    vec3 radial = origin / radius;
    float radialCosine = clamp(dot(radial, direction), -1.0, 1.0);
    vec3 transverse = direction - radial * radialCosine;
    float transverseLength = length(transverse);
    if (transverseLength < 1e-5) return HeartRayTrace(radialCosine < 0.0, direction);

    vec3 tangent = transverse / transverseLength;
    float inverseRadius = 1.0 / radius;
    float radiusDerivative = -inverseRadius * radialCosine / transverseLength;
    float energySquared = radiusDerivative * radiusDerivative + inverseRadius * inverseRadius * (1.0 - inverseRadius);
    float apsisDeflection;
    float deflection = heartLookupDeflection(energySquared, inverseRadius, apsisDeflection);
    if (energySquared <= HEART_CRITICAL_ENERGY_SQUARED && inverseRadius > 2.0 / 3.0) {
        deflection = -1.0;
    } else if (radiusDerivative > 0.0) {
        deflection = energySquared < HEART_CRITICAL_ENERGY_SQUARED
            ? 2.0 * apsisDeflection - deflection : -1.0;
    }
    float escapedAngle = acos(radialCosine) + max(deflection, 0.0);
    return HeartRayTrace(deflection < 0.0, radial * cos(escapedAngle) + tangent * sin(escapedAngle));
}
