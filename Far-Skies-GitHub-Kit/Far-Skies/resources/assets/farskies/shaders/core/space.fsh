#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>
layout(location=0) in vec3 ray;
layout(location=0) out vec4 fragColor;

float hash(vec3 p){
 p=fract(p*vec3(.11369,.13787,.09987));
 p+=dot(p,p.yzx+19.19);
 return fract((p.x+p.y)*p.z);
}
float mist(vec2 xy){
 vec2 i=floor(xy),s=fract(xy);
 s=s*s*(3.-2.*s);
 return mix(mix(hash(vec3(i,1.)),hash(vec3(i+vec2(1,0),1.)),s.x),
   mix(hash(vec3(i+vec2(0,1),1.)),hash(vec3(i+1.,1.)),s.x),s.y);
}
// Three dimensional cells keep stars continuous across the six faces.
vec3 stars(vec3 p,float px,float density){
 vec3 cell=floor(p);
 float index=hash(cell);
 if(index>density)return vec3(0);
 float energy=hash(cell+23.);
 vec3 local=fract(p)-.34-.32*vec3(hash(cell+4.),hash(cell+8.),hash(cell+12.));
 float size=clamp(px*.48,.058,.21);
 float d=dot(local,local)/(size*size);
 vec3 tint=mix(vec3(.50,.76,1.),vec3(1.,.84,.65),hash(cell+19.));
 return tint*(.24+energy*energy*1.55)*(exp2(-d)+.07*exp2(-.17*d));
}
void main(){
 vec3 p=normalize(ray);
 float px=max(length(dFdx(p)),length(dFdy(p)));
 vec3 n=normalize(vec3(.41,.81,-.38));
 vec2 uv=vec2(dot(p,normalize(cross(n,vec3(0.,0.,1.)))),p.z)*5.;
 float cloud=mist(uv)+.45*mist(uv*3.4)+.18*mist(uv*10.);
 float band=dot(n,p)+.085*(cloud-.82);
 float veil=exp2(-32.*band*band);
 vec3 sky=vec3(.007,.012,.034)+mix(vec3(.028,.074,.144),vec3(.14,.036,.121),
                            smoothstep(.2,1.1,cloud))*veil*cloud;
 sky+=stars(p*90.,px*90.,.043)+stars(p*161.,px*161.,.010+.030*veil)*.6;
 vec3 sun=normalize(ModelOffset);
 float r=length(p-sun);
 sky+=vec3(1.,.64,.33)*(.013/(r+.012)+.31*exp2(-r*26.));
 sky+=vec3(1.,.96,.86)*(1.-smoothstep(.019,.019+max(.001,px),r));
 fragColor=vec4(sky,smoothstep(.18,.78,ColorModulator.a));
}
