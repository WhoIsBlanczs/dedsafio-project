#version 150
uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
in vec3 skyDir;
out vec4 fragColor;

float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float v=0.0,a=.5;for(int i=0;i<4;i++){v+=a*noise(p);p=mat2(1.6,1.2,-1.2,1.6)*p;a*=.5;}return v/.9375;}

float hash3(vec3 p){return fract(sin(dot(p,vec3(127.1,311.7,74.7)))*43758.5453);}
float noise3(vec3 p){
    vec3 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);
    return mix(mix(mix(hash3(i),hash3(i+vec3(1,0,0)),f.x),
                   mix(hash3(i+vec3(0,1,0)),hash3(i+vec3(1,1,0)),f.x),f.y),
               mix(mix(hash3(i+vec3(0,0,1)),hash3(i+vec3(1,0,1)),f.x),
                   mix(hash3(i+vec3(0,1,1)),hash3(i+vec3(1,1,1)),f.x),f.y),f.z);
}
float cloudNoise(vec3 p){return (noise3(p)*.57+noise3(p*2.03+17.0)*.29+noise3(p*4.07+31.0)*.14);}

void main(){
    vec3 dir=normalize(skyDir);float seconds=ColorModulator.x,blend=ColorModulator.y;
    // A larger visual planet and a gentle near-surface distance curve avoid the
    // miniature-globe effect. Java supplies both values; ship physics stays unchanged.
    float radius=TextureMat[0][0],altitude=TextureMat[1][1];
    // Planet below: 0 Earth, 1 Gleba, 2 Thalassa (the ocean planet).
    bool oceanPlanet=TextureMat[2][2]>1.5;
    bool redPlanet=TextureMat[2][2]>.5&&!oceanPlanet;
    // Thalassa hangs in Earth's orbit sky; the jump axis points at it when it is the destination.
    vec3 thalassaDirection=normalize(vec3(1,.30,-.35));
    bool thalassaVisible=TextureMat[2][3]>.5,jumpToThalassa=TextureMat[1][3]>.5;
    bool destinationRed=TextureMat[2][1]>.5;
    float jump=TextureMat[3][3];
    if((redPlanet||oceanPlanet)&&ColorModulator.z<340.0){
        // A painted cloud panorama gives broad, layered banks instead of repeating noise blobs.
        // Cross-fade an offset copy only at the wrap seam; its own seam is hidden by the primary copy.
        float u=fract(atan(dir.z,dir.x)/6.2831853+.5+seconds*.00012);
        float v=1.0-pow(clamp(dir.y,0.0,1.0),.65);
        float seam=smoothstep(0.0,.06,u)*(1.0-smoothstep(.94,1.0,u));
        vec3 redSky=mix(texture(Sampler0,vec2(fract(u+.5),v)).rgb,texture(Sampler0,vec2(u,v)).rgb,seam);
        vec3 zenith=texture(Sampler0,vec2(.5,0.0)).rgb;
        redSky=mix(redSky,zenith,smoothstep(.86,1.0,dir.y));
        // Gleba: crimson; Thalassa: an everlasting blue dusk over a navy horizon.
        if(redPlanet)redSky*=vec3(.98,.92,.97);
        if(oceanPlanet)redSky+=vec3(.025,.06,.22)*exp(-max(dir.y,0.0)*7.0);   // the last blue glow along the horizon
        redSky=mix(oceanPlanet?vec3(.025,.06,.24):vec3(.42,.035,.055),redSky,smoothstep(-.05,.16,dir.y));
        redSky=mix(redSky,oceanPlanet?vec3(.10,.16,.45):vec3(.77,.52,.54),ColorModulator.w*.9);
        fragColor=vec4(redSky,1.0);return;
    }
    float space=smoothstep(410.0,600.0,ColorModulator.z);
    vec3 color=vec3(.002,.005,.015);
    // Stable stars: a single cheap cell lookup rather than particles or world entities.
    vec2 uv=vec2(atan(dir.z,dir.x),asin(clamp(dir.y,-1.0,1.0)))*vec2(88,88);
    vec2 cell=floor(uv);float star=hash(cell);
    float spot=length(fract(uv)-vec2(.2+.6*hash(cell+31.0),.2+.6*hash(cell+71.0)));
    color+=vec3(.65,.8,1.0)*smoothstep(.075,.0,spot)*step(.965,star)*(.7+.3*sin(seconds*.25+star*90));
    vec3 sunDir=normalize(vec3(.6,.32,-.7));float sun=dot(dir,sunDir);
    vec3 sunRight=normalize(cross(sunDir,vec3(0,1,0))),sunUp=normalize(cross(sunRight,sunDir));
    float sunSquare=max(abs(dot(dir,sunRight)),abs(dot(dir,sunUp)))/max(.001,sun);
    float squareMask=(1.0-smoothstep(.024,.026,sunSquare))*step(0.0,sun);
    vec3 sunPaint=mix(vec3(1.0,.65,.13),vec3(1.0,.98,.72),1.0-smoothstep(.010,.020,sunSquare));
    color+=sunPaint*squareMask*1.2+vec3(1,.58,.15)*.026*exp((sun-1)*65);
    vec3 atmosphere=mix(vec3(.43,.67,.89),vec3(.16,.40,.73),smoothstep(-.08,.8,dir.y));
    color=mix(atmosphere,color,space);
    // A curved planet surface below the camera; it is purely visual and never generates blocks.
    vec3 center=vec3(0,-radius-altitude,0);
    float b=dot(-center,dir),c=dot(center,center)-radius*radius,disc=b*b-c;
    float nearest=-b;
    if(disc>0.0&&nearest>0.0){
        // Stable quadratic root near the surface, where b and sqrt(disc) almost match.
        float t=c/(-b+sqrt(disc));vec3 n=normalize(dir*t-center);
        // Far up in space the whole globe is in view: fewer, larger continents, so it reads as a planet and not as noise.
        float far=smoothstep(2500.0,45000.0,altitude);
        vec2 map=n.xz*mix(24.0,6.0,far)+vec2(2.8,5.3)+vec2(TextureMat[3][0],TextureMat[3][1])*(1.0-far);   // slides as the craft flies over it
        float continents=fbm(map),detail=fbm(map*5.0),mountain=fbm(map*13.0);
        float land=smoothstep(.435,.475,continents);
        vec3 water=mix(vec3(.018,.10,.24),vec3(.025,.30,.42),smoothstep(.31,.45,continents));
        vec3 terrain=mix(vec3(.12,.28,.08),vec3(.32,.42,.17),detail);
        terrain=mix(terrain,vec3(.61,.49,.27),smoothstep(.64,.77,detail));
        terrain=mix(terrain,vec3(.8,.82,.75),smoothstep(.72,.86,mountain)*smoothstep(.56,.68,continents));
        // Fine surface grain has no fixed image resolution. Fade subpixel detail
        // before it can shimmer, and skip it when it is too far away to contribute.
        float surfaceGrain=.5;
        if(altitude<900.0){
            vec2 local=map*90.0;
            float footprint=max(length(dFdx(local)),length(dFdy(local)));
            float resolved=1.0-smoothstep(.15,.85,footprint);
            if(resolved>.001){
                float grain=noise(local)*.65+noise(local*2.07+vec2(17.3,-29.1))*.35;
                surfaceGrain=mix(.5,grain,resolved);
            }
        }
        terrain*=1.0+(surfaceGrain-.5)*.18;
        water*=1.0+(surfaceGrain-.5)*.035;
        vec3 planet=mix(water,terrain,land);
        float coast=(1.0-smoothstep(.0,.025,abs(continents-.455)))*.16;planet+=vec3(.15,.24,.17)*coast;
        if(oceanPlanet){
            // A deep navy ocean, turquoise shallows ringing rare small islands.
            float isle=smoothstep(.705,.715,continents),shallow=smoothstep(.62,.705,continents);
            vec3 sea=mix(vec3(.004,.018,.07),vec3(.010,.050,.15),smoothstep(.3,.65,detail));
            sea=mix(sea,vec3(.03,.30,.38),shallow*shallow*.85);
            vec3 isleColor=mix(vec3(.36,.37,.40),vec3(.50,.51,.54),smoothstep(.725,.76,continents));   // bare stone
            planet=mix(sea,isleColor,isle)*(1.0+(surfaceGrain-.5)*.06);
        }
        if(redPlanet){
            // Salmon/rust plains with branching dark ravines and sparse crater rims.
            // The destination is still visual; no blocks, mobs or dimension are generated.
            float ravine=1.0-smoothstep(.009,.032,abs(fbm(map*3.6+detail*.65)-.50));
            vec3 red=mix(vec3(.66,.22,.23),vec3(1.0,.57,.54),smoothstep(.28,.76,detail));
            red=mix(red,vec3(.39,.12,.16),ravine*.68);
            vec2 craterMap=map*1.7,id=floor(craterMap);
            vec2 craterCenter=vec2(.25+.5*hash(id),.25+.5*hash(id+19.7));
            float craterRadius=.12+.12*hash(id+41.3),craterDistance=length(fract(craterMap)-craterCenter);
            float craterAA=max(.006,fwidth(craterDistance));
            float rim=(1.0-smoothstep(craterAA,craterAA+.018,abs(craterDistance-craterRadius)))*step(.52,hash(id+7.3));
            red=mix(red,vec3(.52,.20,.23),rim*.45);
            planet=red*(1.0+(surfaceGrain-.5)*.15);
        }else{
        vec2 drift=vec2(seconds*.0006,0);
        float cloudMass=fbm(map*2.3+drift);
        float cloudEdge=cloudMass+(noise(map*34.0+drift)-.5)*.10+(surfaceGrain-.5)*.035;
        float cloudAA=max(.008,fwidth(cloudEdge));
        float clouds=smoothstep(.60-cloudAA,.68+cloudAA,cloudEdge);
        vec3 cloudPaint=mix(vec3(.72,.79,.85),vec3(.95,.96,.98),smoothstep(.60,.79,cloudMass));
        planet=mix(planet,cloudPaint,clouds*.9);
        if(oceanPlanet){
            // Rare spiral storms over the open sea.
            vec2 stormMap=map*.55,stormId=floor(stormMap);
            vec2 eye=fract(stormMap)-.5-(vec2(hash(stormId),hash(stormId+3.1))-.5)*.3;
            float r=length(eye),swirl=sin(atan(eye.y,eye.x)*2.0+log(r+.02)*9.0-seconds*.02)*.5+.5;
            float storm=step(.70,hash(stormId+9.7))*smoothstep(.30,.05,r)*smoothstep(.35,.75,swirl+fbm(map*9.0)*.35);
            planet=mix(planet,cloudPaint,clamp(storm,0.0,1.0)*.92);
        }
        }
        float light=.37+.63*max(0.0,dot(n,normalize(vec3(.55,.9,-.4))));planet*=light;
        if(oceanPlanet)planet*=vec3(.55,.62,1.0)*.75;   // everlasting blue dusk
        float rim=pow(1.0-max(0.0,dot(n,-dir)),3.5);
        color=mix(planet,redPlanet?vec3(.21,.25,.56):vec3(.08,.35,.66),rim*.75);
        color=mix(color,vec3(.48,.67,.81),(1.0-space)*(.16+rim*.32));
    }else{
        // Keep haze continuous across the geometric horizon when very close
        // to the surface: a nearest>0 branch creates a visible straight band.
        float forwardDistance=max(0.0,nearest);
        float closest=sqrt(max(0.0,dot(center,center)-forwardDistance*forwardDistance));
        float glow=exp(-max(0.0,closest-radius)/38.0)*.45*exp(-max(0.0,dir.y)*18.0);
        color+=vec3(.09,.37,.75)*glow;
    }
    // A small, distant destination is visible before the craft turns toward it.
    // Its direction is the same fixed world direction used by the ship navigation.
    vec3 destinationDirection=normalize(vec3(0,.225,1));
    // Distant worlds are camera-facing 2-D paintings. No sphere raycast or rotating geometry.
    vec3 destinationRight=vec3(1,0,0),destinationUp=normalize(cross(destinationDirection,destinationRight));
    float targetFacing=dot(dir,destinationDirection),targetSize=mix(.035,.18,jumpToThalassa?0.0:TextureMat[2][0]);
    vec2 targetUv=vec2(dot(dir,destinationRight),-dot(dir,destinationUp))/(2.0*targetSize*max(.001,targetFacing))+.5;
    vec4 targetSprite=vec4(0);
    if(targetFacing>0.0&&ColorModulator.z>440.0&&all(greaterThanEqual(targetUv,vec2(0)))&&all(lessThanEqual(targetUv,vec2(1)))){
        targetSprite=destinationRed?texture(Sampler0,targetUv):texture(Sampler1,targetUv);
        // The close destination disappears under the transit veil. After arrival,
        // the opposite planet returns at its normal distant size, never enlarged.
        float targetVisibility=jump<0.0?1.0:1.0-smoothstep(.42,.55,jump);
        color=mix(color,targetSprite.rgb,targetSprite.a*targetVisibility);
    }
    if(jumpToThalassa)targetSprite=vec4(0);   // the arrival glow belongs to Thalassa, never to the other painting
    if(thalassaVisible){
        // Thalassa: the same kind of painting, seen from Earth's orbit (Sampler1 carries it while at home).
        vec3 tRight=normalize(cross(vec3(0,1,0),thalassaDirection)),tUp=normalize(cross(thalassaDirection,tRight));
        float tFacing=dot(dir,thalassaDirection),tSize=mix(.030,.18,jumpToThalassa?TextureMat[2][0]:0.0);
        vec2 tUv=vec2(dot(dir,tRight),-dot(dir,tUp))/(2.0*tSize*max(.001,tFacing))+.5;
        if(tFacing>0.0&&ColorModulator.z>440.0&&all(greaterThanEqual(tUv,vec2(0)))&&all(lessThanEqual(tUv,vec2(1)))){
            vec4 tSprite=texture(Sampler1,tUv);
            float tVisibility=jump<0.0?1.0:1.0-smoothstep(.42,.55,jump);
            color=mix(color,tSprite.rgb,tSprite.a*tVisibility);
            if(jumpToThalassa)targetSprite=tSprite;
        }
    }
    // A dense atmospheric cloud deck masks the change of sky. Height drives it for every player,
    // including ordinary creative flight; no particles, extra chunks or server work are needed.
    // Java supplies the shared height envelope, also used for fog and tests.
    float cloudDeck=ColorModulator.w;
    float density=0.0;
    vec3 cloudColor=vec3(0.0);
    if(cloudDeck>.001){
    // Continuous 3-D coordinates wrap every viewing direction without a flat
    // projection, horizon streaks, polar pinching or visible cube-face seams.
    // Near billows and a farther haze move by different amounts while rising.
    // World-anchored, irregular scales avoid the same fuzzy pattern all around.
    vec3 origin=vec3(ModelOffset.x*500.0,ColorModulator.z*.018,ModelOffset.y*500.0);
    origin+=vec3(seconds*.003,0.0,seconds*.002);
    vec3 nearCloud=origin+dir*2.7,farCloud=origin+dir*7.4;
    float broad=noise3(nearCloud*.62+13.7);
    float puff=noise3(nearCloud*1.57+vec3(broad*1.4,21.3,-7.1));
    float detail=noise3(nearCloud*7.13+37.1);
    float distant=noise3(farCloud*.47-19.3);
    float light=smoothstep(.28,.72,broad*.48+puff*.38+detail*.14);
    // Individual banks clear at different times instead of fading the whole
    // repeated sky pattern uniformly. The opaque middle still hides the swap.
    float openings=(broad*.65+puff*.35-.5)*2.2*4.0*cloudDeck*(1.0-cloudDeck);
    density=smoothstep(0.0,1.0,clamp(cloudDeck+openings,0.0,1.0));
    cloudColor=mix(vec3(.56,.65,.74),vec3(.98,.985,1.0),light);
    vec3 distantHaze=mix(vec3(.73,.81,.88),vec3(.95,.97,1.0),distant);
    cloudColor=mix(cloudColor,distantHaze,.12+smoothstep(.45,.8,distant)*.2);
    cloudColor+=vec3(.026,.023,.018)*max(0.0,dot(dir,sunDir))*smoothstep(.35,.6,puff);
    if(redPlanet)cloudColor*=vec3(1.0,.73,.76);
    if(oceanPlanet)cloudColor*=vec3(.26,.34,.72);
    }
    // Entry covers the vanilla sky; the opaque middle conceals the terrain
    // swap. Only the exit reveals the nearby planet, without fading back
    // through the old sky while the two layers cross over.
    float opacity=max(max(blend,ModelOffset.z),density);
    if(oceanPlanet)atmosphere=vec3(.07,.15,.48);
    color=mix(atmosphere,color,step(370.0,ColorModulator.z));
    vec3 composed=(cloudColor*density+color*max(0.0,opacity-density))/max(opacity,.0001);
    if(jump>=0.0){
        // Hyperspace: the stars stretch into long lines rushing out from the point ahead, a blue tunnel swirls around
        // the ship while it crosses, and at the end the lines shrink back into stars around the destination.
        float enter=smoothstep(.02,.17,jump);                       // stars stretching
        float exitP=smoothstep(.80,.95,jump);                       // lines shrinking back
        float speed=enter*(1.0-exitP);
        float tunnel=smoothstep(.15,.24,jump)*(1.0-smoothstep(.76,.86,jump));
        // Distance travelled: slow at first, then very fast; it keeps growing so the lines never run backwards.
        float travel=jump*jump*6.0+smoothstep(.1,.25,jump)*jump*55.0;
        vec3 jumpDirection=jumpToThalassa?thalassaDirection:destinationDirection;
        vec3 across=normalize(cross(vec3(0,1,0),jumpDirection)),vertical=normalize(cross(jumpDirection,across));
        float forward=dot(dir,jumpDirection);
        vec2 tunnelUv=vec2(dot(dir,across),dot(dir,vertical))/max(.05,abs(forward));
        float radial=length(tunnelUv),angle=atan(tunnelUv.y,tunnelUv.x)/6.2831853+.5;
        vec3 lines=vec3(0);
        for(int layer=0;layer<3;layer++){
            float lanes=180.0+float(layer)*130.0;
            float lane=floor(angle*lanes),seed=hash(vec2(lane,7.3+float(layer)*19.1)),seed2=hash(vec2(lane,41.9+float(layer)*5.7));
            if(seed<.62)continue;
            float side=abs(fract(angle*lanes)-.5);
            float lateral=.25+seed2*1.6;                             // how far the star sits from the travel axis
            float z=fract(seed*3.17-travel*(.25+.2*seed2))*3.0+.08;  // its depth ahead of the ship
            float len=.003+speed*speed*(6.0+seed*10.0);                     // how much it smears with speed
            float head=lateral/z,tail=lateral/(z+len);
            float on=smoothstep(tail-.01,tail+.02,radial)*(1.0-smoothstep(head,head+.015+.01*speed,radial));
            float fade=clamp((radial-tail)/max(.001,head-tail),0.0,1.0);
            float width=(.05+.18*(1.0-speed))*(1.0+radial*.15);
            float thin=1.0-smoothstep(width*.4,width,side*2.0);
            float bright=(.25+.75*fade)*smoothstep(3.1,2.2,z);
            lines+=mix(vec3(.55,.75,1.0),vec3(1.0),fade*.7)*on*thin*bright;
        }
        lines*=smoothstep(.02,.12,radial);
        // The tunnel: blue and white bands flowing past, twisting slowly.
        float depth=1.0/max(radial,.02);
        float swirl=fbm(vec2(angle*34.0+depth*.02+jump*2.0,depth*.18-travel*.55));
        float band2=fbm(vec2(angle*90.0-jump*1.5,depth*.35-travel*1.1));
        vec3 tunnelColor=mix(vec3(.01,.03,.14),vec3(.16,.40,.95),smoothstep(.40,.80,swirl));
        tunnelColor+=vec3(.75,.9,1.0)*pow(smoothstep(.58,.92,band2),2.0)*.7;
        tunnelColor*=smoothstep(.05,.6,radial);   // both ends of the axis: no seam when looking sideways or back
        // A bright core straight ahead, and a flash on entering and on arriving.
        float core=exp(-radial*radial*140.0)*smoothstep(-.2,.6,forward);
        float flash=exp(-pow((jump-.17)/.025,2.0))+exp(-pow((jump-.86)/.025,2.0))*.5;
        composed*=1.0-max(tunnel,speed*.85)*.97;
        composed=mix(composed,targetSprite.rgb,max(0.0,targetSprite.a*exitP*.8));
        composed+=tunnelColor*tunnel*.9+lines*(.4+.6*speed+.6*tunnel)+vec3(.85,.93,1.0)*core*(.9*tunnel+speed*.3)+vec3(.85,.93,1.0)*flash*.9;
        opacity=1.0;
    }
    fragColor=vec4(clamp(composed,0.0,1.0),opacity);
}
