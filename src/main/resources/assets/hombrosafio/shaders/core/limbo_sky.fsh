#version 150
uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
in vec3 skyDir;
out vec4 fragColor;
void main(){
 if(ColorModulator.y<.5){fragColor=vec4(.025,.022,.035,1.);return;}
 vec3 d=normalize(skyDir);float a=atan(d.z,d.x),t=ColorModulator.x*.025;
 vec3 color=mix(vec3(.10,.015,.18),vec3(.40,.035,.62),exp(-abs(d.y)*4.0));
 float veil=0.;
 for(int i=0;i<5;i++){
  float f=float(i),line=.18+.09*sin(a*3.+t+f*1.8)+.04*sin(a*11.-t*.6+f);
  float stripe=exp(-abs(d.y-line-f*.055)*37.)*(.45+.55*pow(.5+.5*sin(a*25.+f+t),2.));
  float curtain=exp(-abs(d.y-line-f*.055)*12.)*pow(.5+.5*sin(a*52.+f+t*.5),10.)*smoothstep(.05,.3,d.y);
  color+=mix(vec3(.03,1.,.40),vec3(.55,.10,.85),.5+.5*sin(a*2.+f))*(stripe*.55+curtain*.22);
 }
 float stars=pow(max(0.,sin(a*719.)*sin(d.y*995.)),100.)*smoothstep(.15,.6,d.y);
 fragColor=vec4(color+stars*.3,1.);
}
