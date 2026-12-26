#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:fullscreen_triangle.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
layout(location=0) out vec2 texCoord;
layout(location=1) out vec3 ray;
void main(){
 vec2 p=fullscreen_triangle_position();
 texCoord=p*.5+.5;
 vec3 cam=vec3(p.x/ProjMat[0][0],p.y/ProjMat[1][1],-1.0);
 ray=mat3(TextureMat)*transpose(mat3(ModelViewMat))*cam;
 // Reversed Z. Keep the cabin, the pilot and close geometry in front of this pass.
 gl_Position=vec4(p,0.00084,1.);
}
