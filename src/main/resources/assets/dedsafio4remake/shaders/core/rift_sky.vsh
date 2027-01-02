#version 150

uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;

uniform mat4 ProjMat;


in vec3 Position;

out vec3 skyDir;

void main() {
    vec4 clip = ProjMat * ModelViewMat * vec4(Position, 1.0);
    gl_Position = vec4(clip.xy, clip.w * 0.99999, clip.w);
    skyDir = Position;
}

