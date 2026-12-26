#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>

layout(location=0) in vec4 vertexColor;
layout(location=1) in vec3 cubePosition;
layout(location=0) out vec4 fragColor;

float hash31(vec3 p){
 p=fract(p*.1031);
 p+=dot(p,p.yzx+33.33);
 return fract((p.x+p.y)*p.z);
}
float vapor(vec3 p){
 vec3 i=floor(p), q=fract(p);
 q=q*q*(3.-2.*q);
 vec2 k=vec2(1.,0.);
 return mix(mix(mix(hash31(i),hash31(i+k.xyy),q.x),mix(hash31(i+k.yxy),hash31(i+k.xxy),q.x),q.y),
            mix(mix(hash31(i+k.yyx),hash31(i+k.xyx),q.x),mix(hash31(i+k.yxx),hash31(i+k.xxx),q.x),q.y),q.z);
}
void main(){
 float radius=ColorModulator.x,orbit=ColorModulator.z;
 vec3 pos=cubePosition/radius;
 vec3 unit=normalize(pos);
 vec3 norm=normalize(sign(pos)*pow(abs(pos),vec3(5.0)));
 vec3 view=normalize(TextureMat[3].xyz-cubePosition);
 float sunlight=dot(norm,ModelOffset);
 float daylight=smoothstep(-.24,.27,sunlight);
 float horizon=pow(clamp(1.-dot(norm,view),0.,1.),2.4);
 float rim=smoothstep(.86,1.035,max(min(abs(pos.x),abs(pos.y)),min(abs(pos.z),max(abs(pos.x),abs(pos.y)))));
 vec3 mist=vec3(.37,.69,1.);
 vec3 surface=vertexColor.rgb;
 if(orbit>.20){
   vec3 uv=unit*vec3(6.,12.,6.);
   float patch=.62*vapor(uv)+.29*vapor(uv*2.87)+.09*vapor(uv*8.2);
   float clouds=smoothstep(.54,.76,patch)*smoothstep(.2,.75,orbit);
   surface=mix(surface,vec3(.89,.95,1.),clouds*.68);
 }
 vec3 color=surface*mix(vec3(.10,.15,.27),vec3(1.05,1.04,1.),daylight);
 color=mix(color,mist*(.18+.82*daylight),max(rim*.38,horizon*.53));
 color+=vec3(.34,.14,.04)*max(0.,1.-abs(sunlight)*4.)*(.4+rim);
 fragColor=vec4(color,smoothstep(.0,.25,orbit));
}
