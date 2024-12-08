#version 330 core

// Interpolated input from the vertex shader
in vec2 v_position;

// Uniforms from the CPU
uniform vec4 u_color;  // Custom path color

// Output color of the pixel
out vec4 fragColor;

void main() {
    // Example: simple flat color rendering
    fragColor = u_color;
}
