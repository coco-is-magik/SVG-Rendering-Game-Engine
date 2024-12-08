#version 330 core

// Vertex attributes passed from the CPU
layout(location = 0) in vec2 a_position;

// Uniforms (constants passed from the CPU)
uniform mat4 u_projTrans;  // Projection and transformation matrix

// Output to the next shader stage
out vec2 v_position;

void main() {
    v_position = a_position;  // Pass position to fragment shader
    gl_Position = u_projTrans * vec4(a_position, 0.0, 1.0);  // Final screen position
}
