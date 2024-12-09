#ifdef GL_ES
precision mediump float;
#endif

uniform vec4 u_color;  // Will be set from code for each shape

void main() {
    gl_FragColor = u_color;
}
