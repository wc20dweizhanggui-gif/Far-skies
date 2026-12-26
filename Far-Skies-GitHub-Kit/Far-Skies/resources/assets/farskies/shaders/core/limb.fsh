#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
uniform sampler2D InSampler;
layout(location=0) in vec2 texCoord;
layout(location=1) in vec3 ray;
layout(location=0) out vec4 fragColor;
void main(){
 // Intersect in the cube's reference frame, including the live chunks under the camera.
 // A screen-radius mask leaves the nadir pin-sharp.
 float radius=ColorModulator.x, altitude=ColorModulator.y;
 vec3 camera=TextureMat[3].xyz;
 vec3 ranges=vec3(radius+min(52.,radius*.21));
 vec3 a=(-ranges-camera)/ray, b=(ranges-camera)/ray;
 vec3 low=min(a,b), high=max(a,b);
 float near=max(low.x,max(low.y,low.z)), far=min(high.x,min(high.y,high.z));
 if(far<=max(0.,near))discard;
 float blend=smoothstep(.017,.73,altitude);
 vec2 size=vec2(textureSize(InSampler,0));
 vec2 d=(.87+blend*.8)*clamp(size.y/700.,.85,2.5)/size;
 vec3 src=texture(InSampler,texCoord).rgb;
 vec3 mean=(texture(InSampler,texCoord+d).rgb+texture(InSampler,texCoord-d).rgb+
            texture(InSampler,texCoord+vec2(d.x,-d.y)).rgb+
            texture(InSampler,texCoord+vec2(-d.x,d.y)).rgb)*.25;
 vec3 soft=mix(src,mean,.68*blend);
 vec3 air=vec3(.34,.58,.89)*clamp(dot(soft,vec3(.3,.58,.12))*1.7,.0,1.);
 fragColor=vec4(mix(soft,air,.15*blend),1.);
}
