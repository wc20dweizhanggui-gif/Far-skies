#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:fullscreen_triangle.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
layout(location=0) out vec3 ray;
void main(){
 vec2 p=fullscreen_triangle_position();
 vec3 view=vec3(p.x/ProjMat[0][0],p.y/ProjMat[1][1],-1.0);
 ray=mat3(TextureMat)*transpose(mat3(ModelViewMat))*view;
 gl_Position=vec4(p,0.0000001,1.);
}
