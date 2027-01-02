# Convierte recursos y datos de la 26.3 (en O) a la 1.21.1. Se puede repetir: rehace assets/ data/ resourcepacks/ gulag/
import re,os,json,shutil,glob,collections
O='/tmp/rbn/';R='/home/claude/w/h121t/src/main/resources/'
AV=collections.Counter()
for d in('assets','data','resourcepacks','gulag'):shutil.rmtree(R+d,ignore_errors=True)
def w(p,j):
    os.makedirs(os.path.dirname(p),exist_ok=True)
    open(p,'w').write(j if isinstance(j,str) else json.dumps(j,ensure_ascii=False,separators=(',',':')))
L=lambda f:json.load(open(f))
def cp(a,b):os.makedirs(os.path.dirname(b),exist_ok=True);shutil.copy(a,b)
ID=lambda s:s if ':' in s else 'minecraft:'+s
# ---- recursos visuales
TIN={};ESP={}
def modelo(j):
    t=j.get('textures')
    if t:j['textures']={k:(v['sprite'] if isinstance(v,dict) else v) for k,v in t.items()}
    for e in j.get('elements',[]):
        r=e.get('rotation')
        if r and 'angle' not in r:
            ej=[(a,r[a]) for a in'xyz' if r.get(a)]
            if len(ej)>1:AV['giro multiple en modelo']+=1
            a,v=max(ej,key=lambda q:abs(q[1])) if ej else('y',0)
            e['rotation']=r={'origin':r.get('origin',[8,8,8]),'axis':a,'angle':v,**({'rescale':True} if r.get('rescale') else {})}
        if r:
            v=min((-45,-22.5,0,22.5,45),key=lambda q:abs(q-r['angle']))
            if abs(v-r['angle'])>.01:AV['angulo redondeado']+=1
            r['angle']=v
    return j
for f in glob.glob(O+'assets/**',recursive=True):
    if not os.path.isfile(f):continue
    r=os.path.relpath(f,O);p=r.split('/');ns=p[1]
    if p[2] in('items','equipment','shaders'):continue
    if p[2]=='geckolib':
        b='/'.join(p[4:]);cp(f,R+f'assets/{ns}/'+('geo/' if p[3]=='models' else 'animations/')+b);continue
    if 'entity/equipment' in r:
        capa=2 if 'leggings' in r else 1;cp(f,R+f'assets/{ns}/textures/models/armor/{os.path.basename(f)[:-4]}_layer_{capa}.png');continue
    if p[2]=='models':w(R+r,modelo(L(f)));continue
    cp(f,R+r)
def hoja(m):
    while m['type']!='minecraft:model':
        if m['type'].endswith('condition'):m=m['on_false']
        elif m['type'].endswith('select'):m=m['cases'][0]['model']
        elif m['type'].endswith('range_dispatch'):m=m['fallback']
        elif m['type'].endswith('special'):return m['base']
        else:raise Exception(m)
    return m['model']
for f in glob.glob(O+'assets/*/items/*.json'):
    ns=f.split('/')[-3];n=os.path.basename(f)[:-5];m=L(f)['model'];t=m['type'].split(':')[1];d=R+f'assets/{ns}/models/item/{n}.json';base=hoja(m)
    if t=='model' and 'tints' in m:TIN[f'{ns}:{n}']=m['tints']
    ov=[]
    if t=='condition' and 'bow' in n:
        k=m['on_true'];ov=[{'predicate':{'pulling':1},'model':k['fallback']['model']}]+[{'predicate':{'pulling':1,'pull':e['threshold']},'model':e['model']['model']} for e in k['entries']]
    elif t=='range_dispatch':ov=[{'predicate':{'custom_model_data':e['threshold']},'model':e['model']['model']} for e in m['entries']]
    elif t!='model':ESP[f'{ns}:{n}']=m
    if base==f'{ns}:item/{n}':
        if ov:j=L(d);j['overrides']=ov;w(d,j)
    else:w(d,{'parent':base,**({'overrides':ov} if ov else {})})
w(R+'assets/hombrosafio/tintes.json',TIN);w(R+'assets/hombrosafio/especiales.json',ESP)
# ---- datos
def ing(x):
    if x=='minecraft:netherite_spear':x='minecraft:netherite_sword'
    if isinstance(x,list):return [ing(y) for y in x]
    return {'tag':x[1:]} if x.startswith('#') else {'item':x}
def receta(j):
    if j['type']=='minecraft:crafting_dye':return None
    for k in('template','base','addition','ingredient'):
        if k in j:j[k]=ing(j[k])
    if 'ingredients' in j:j['ingredients']=[ing(x) for x in j['ingredients']]
    if 'key' in j:j['key']={k:ing(v) for k,v in j['key'].items()}
    return j
def pred(x):
    if isinstance(x,dict):return {(k[10:] if k.startswith('minecraft:') and k!='minecraft:enchantments' else k):pred(v) for k,v in x.items()}
    return [pred(y) for y in x] if isinstance(x,list) else x
SEDA=[{'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}}]
def cond(c):
    if isinstance(c,list):return [x for y in c for x in cond(y)]
    if isinstance(c,str):
        if 'silk' in c:return SEDA
        if 'shear' in c:return [{'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}]
        AV['condicion '+c]+=1;return []
    c=dict(c);c['condition']=c.pop('type',c.get('condition')).replace('match_block','block_state_property')
    if 'block_state' in c['condition'] and 'blocks' in c:c['block']=c.pop('blocks');c['properties']=c.pop('state')
    if 'entity_prop' in c['condition']:c['predicate']=pred(c['predicate'])
    return [c]
def fun(m):
    o=[]
    for x in m if isinstance(m,list) else [m]:
        x=dict(x);x['function']=x.pop('type',x.get('function'))
        if 'condition' in x:x['conditions']=cond(x.pop('condition'))
        o.append(x)
    return o
def nodo(e):
    e=dict(e)
    if 'modifier' in e:e['functions']=fun(e.pop('modifier'))
    if 'condition' in e:e['conditions']=cond(e.pop('condition'))
    if e.get('type')=='minecraft:tag' and 'items' in e:e['name']=e.pop('items').lstrip('#')
    for k in('children','entries','pools'):
        if k in e:e[k]=[nodo(x) for x in e[k]]
    return e
def arbol(x):
    "condiciones de entidad dentro de logros"
    if isinstance(x,dict):
        if str(x.get('type','')).startswith('minecraft:entity_prop'):return cond(x)
        return {k:arbol(v) for k,v in x.items()}
    return [arbol(y) for y in x] if isinstance(x,list) else x
col=lambda h:int(h.lstrip('#')[-6:],16)
DT={'limbo':'hombrosafio/dimension_type/limbo','red_planet':'hombrosafio/dimension_type/red_planet','selva_ancestral':'hombrosafio/dimension_type/selva_ancestral','thalassa':'hombrosafio/dimension_type/thalassa','selva_jurasica':'hombroafio/dimension_type/jurassic','llanura_primitiva':'hombroafio/dimension_type/jurassic','pantano_cretacico':'hombroafio/dimension_type/jurassic'}
tiempo={'thalassa':13500,'space':18000,'red_planet':6000,'limbo':6000,'selva_ancestral':6000}
def estado(s):
    if isinstance(s,str):return {'Name':ID(s)}
    if 'Name' in s:return s
    q={'Name':ID(s['id'])}
    if s.get('properties'):q['Properties']={k:v for k,v in s['properties'].items() if k=='axis'} or s['properties']
    return q
def prov(p):return p if isinstance(p,dict) and 'type' in p else {'type':'minecraft:simple_state_provider','state':estado(p)}
ETI=collections.defaultdict(list)
ETQ={'block/supports_vegetation':'block/dirt','item/cauldron_can_remove_dye':'item/dyeable'}
def dato(f,base):
    r=os.path.relpath(f,base);p=r.split('/')
    if not f.endswith('.json') or p[0]!='data':return cp(f,D+r) if 'src' not in r else None
    t=p[2];n=os.path.basename(f)[:-5]
    if t in('mountain','coliseo','cpm'):return cp(f,D+r)
    j=L(f)
    if t=='recipe':
        j=receta(j)
        if j:w(D+r,j)
    elif t=='loot_table':
        j=nodo(j);j.setdefault('random_sequence',p[1]+':'+'/'.join(p[3:])[:-5]);w(D+r,j)
    elif t=='advancement':
        for c in j.get('criteria',{}).values():
            x=c.get('conditions',{})
            if 'recipes' in x:v=x.pop('recipes');x['recipe']=v if isinstance(v,str) else v[0]
        w(D+r,arbol(j))
    elif t=='tags':
        k='/'.join(p[3:])[:-5]
        if k=='enchantment/tooltip_order':return
        k=ETQ.get(k,k);v=[({'id':x,'required':False} if isinstance(x,str) else x) for x in j['values']]
        ETI[(D,p[1],k)]+=v
        if j.get('replace'):ETI[(D,p[1],k,'r')]=1
    elif t=='dimension_type':
        q={'ultrawarm':False,'natural':False,'coordinate_scale':1.0,'has_skylight':j['has_skylight'],'has_ceiling':j['has_ceiling'],'ambient_light':0.9 if n=='space' else j['ambient_light'],'piglin_safe':False,'bed_works':False,'respawn_anchor_works':False,'has_raids':False,'logical_height':j['logical_height'],'min_y':j['min_y'],'height':j['height'],'infiniburn':j['infiniburn'],'effects':f'{p[1]}:{n}','monster_spawn_light_level':j['monster_spawn_light_level'],'monster_spawn_block_light_limit':j['monster_spawn_block_light_limit']}
        if n in tiempo:q['fixed_time']=tiempo[n]
        w(D+r,q)
    elif t=='dimension':w(D+r,json.loads(json.dumps(j).replace('minecraft:the_void','hombrosafio:espacio') if 'space' in n else json.dumps(j)))
    elif t=='worldgen':
        k=p[3]
        if k in('noise_settings','material_rule','density_function'):return
        if k=='configured_feature':return
        if k=='biome':
            a={**L(O+'data/'+DT[n]+'.json')['attributes'],**j['attributes']};g=lambda k,d:col(a.get('minecraft:visual/'+k,d))
            e={k:col(v) if str(v).startswith('#') else v for k,v in j['effects'].items()};e.update(fog_color=g('fog_color','#c0d8ff'),sky_color=g('sky_color','#78a7ff'),water_fog_color=g('water_fog_color','#050533'));e.setdefault('water_color',0x3f76e4)
            sp=(a.get('minecraft:gameplay/natural_mob_spawns') or {}).get('argument',{}).get('spawns_by_category',{})
            mm=lambda c,i:c if isinstance(c,int) else c[i]
            sp={k:[{'type':x['type'],'weight':x['weight'],'minCount':mm(x['count'],'min_inclusive'),'maxCount':mm(x['count'],'max_inclusive')} for x in v] for k,v in sp.items()}
            w(D+r,{'has_precipitation':j['has_precipitation'],'temperature':j['temperature'],'downfall':j['downfall'],'effects':e,'spawners':sp,'spawn_costs':{},'carvers':{'air':j['carvers']} if j['carvers'] else {},'features':j['features']})
        elif k=='feature':
            ty=j.pop('type');c=j
            if 'trunk_provider' in j:
                j.pop('below_trunk_provider',None);j['trunk_provider']=prov(j['trunk_provider']);j['foliage_provider']=prov(j['foliage_provider']);j['dirt_provider']=prov({'id':'minecraft:dirt'});j['force_dirt']=False
            for x in j.get('targets',[]):x['state']=estado(x['state'])
            w(D+'/'.join(p[:3]+['configured_feature']+p[4:]),{'type':ty,'config':c})
        else:w(D+r,j)
    else:w(D+r,j)
D=R
for f in glob.glob(O+'data/**',recursive=True):
    if os.path.isfile(f):dato(f,O)
w(R+'data/hombrosafio/worldgen/biome/espacio.json',{'has_precipitation':False,'temperature':0.5,'downfall':0.0,'effects':{'fog_color':0x000206,'sky_color':0x000206,'water_color':0x3f76e4,'water_fog_color':0x050533},'spawners':{},'spawn_costs':{},'carvers':{},'features':[]})
for q in sorted(glob.glob(O+'resourcepacks/*/')):
    n=q.rstrip('/').split('/')[-1];D=R+f'resourcepacks/{n}/'
    for f in glob.glob(q+'**',recursive=True):
        if os.path.isfile(f):dato(f,q)
    w(D+'pack.mcmeta',{'pack':{'pack_format':48,'description':'Micosafio '+n}})
D=R
IDA=['hombrosafio:cube_drone','hombrosafio:cube_gunship','hombrosafio:cube_carrier','hombrosafio:cube_reactor']
def eti(k,v):ETI[(R,'minecraft',k)]+=[{'id':x,'required':False} for x in v]
eti('entity_type/can_breathe_under_water',['hombrosafio:leviatan','hombrosafio:leviatan_boss',*IDA])
eti('item/netherite_tool_materials',['minecraft:netherite_ingot'])
for k,v in ETI.items():
    if len(k)==4:continue
    w(k[0]+f'data/{k[1]}/tags/{k[2]}.json',{'replace':bool(ETI.get(k+('r',))),'values':v})
for f in glob.glob(O+'gulag/*'):cp(f,R+'gulag/'+os.path.basename(f))
for f in glob.glob(O+'*')+glob.glob(O+'credits/*'):
    if os.path.isfile(f) and re.search(r'LICENSE|COPYING|CREDITS|NOTICE|credits/',f):cp(f,R+os.path.relpath(f,O))
# ---- fabric.mod.json y mixins
J=L(O+'fabric.mod.json');SRC='src/main/java/'
hay=lambda c:os.path.exists('/home/claude/w/h121t/'+SRC+c.replace('.','/')+'.java')
E={k:[c for c in v if hay(c)] for k,v in J['entrypoints'].items()}
E['main'].insert(0,'ar.hombrosafio.compat.Arranque');E['client'].insert(0,'ar.hombrosafio.compat.cliente.ClienteArranque');E={k:v for k,v in E.items() if v and k!='cpmapi'}
M=L(O+'hombrosafio.mixins.json');P='ar.hombrosafio.mixin.'
alg=sorted(os.path.basename(f)[:-5] for f in glob.glob('/home/claude/w/h121t/'+SRC+'ar/hombrosafio/mixin/*.java'))
cli=set(M['client'])|{'RiftNieblaMixin'};M['mixins']=[m for m in alg if m not in cli and not open('/home/claude/w/h121t/'+SRC+f'ar/hombrosafio/mixin/{m}.java').read().count('//CLIENTE')];M['client']=[m for m in alg if m not in M['mixins']]
M['compatibilityLevel']='JAVA_21';w(R+'hombrosafio.mixins.json',json.dumps(M,indent=1))
J.update(version='0.33.13-micosafio.28+1.21.1',entrypoints=E,mixins=['hombrosafio.mixins.json'],depends={'fabricloader':'>=0.16.0','minecraft':'1.21.1','java':'>=21','fabric-api':'*','geckolib':'>=4.7'});w(R+'fabric.mod.json',json.dumps(J,ensure_ascii=False,indent=1))
print(dict(AV));print('especiales',list(ESP))
# ---- shaders: de GLSL con bloques (26.x) a uniformes sueltos (1.21.1)
UN={'ModelViewMat':('matrix4x4',16),'ProjMat':('matrix4x4',16),'TextureMat':('matrix4x4',16),'ColorModulator':('float',4),'ModelOffset':('float',3),'GameTime':('float',1),'ScreenSize':('float',2),'FogStart':('float',1),'FogEnd':('float',1),'FogColor':('float',4)}
INC={'dynamictransforms':'uniform mat4 ModelViewMat;\nuniform mat4 TextureMat;\nuniform vec4 ColorModulator;\nuniform vec3 ModelOffset;\n','projection':'uniform mat4 ProjMat;\n','globals':'uniform float GameTime;\nuniform vec2 ScreenSize;\n','oit':'','fog':'''uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
#define FogEnvironmentalStart FogStart
#define FogEnvironmentalEnd FogEnd
#define FogRenderDistanceStart FogStart
#define FogRenderDistanceEnd FogEnd
float fog_spherical_distance(vec3 p) { return length(p); }
float fog_cylindrical_distance(vec3 p) { return max(length(p.xz), abs(p.y)); }
float linear_fog_value(float d, float a, float b) { return d <= a ? 0.0 : (d < b ? smoothstep(a, b, d) : 1.0); }
float total_fog_value(float s, float c, float a, float b, float e, float f) { return max(linear_fog_value(s, a, b), linear_fog_value(c, e, f)); }
vec4 apply_fog(vec4 color, float s, float c, float a, float b, float e, float f, vec4 fogc) { return vec4(mix(color.rgb, fogc.rgb, total_fog_value(s, c, a, b, e, f) * fogc.a), color.a); }
'''}
def sombra(f,defs=''):
    s=open(f).read();s=s.replace('#version 330','#version 150'+defs);s=re.sub(r'#extension.*\n','',s);s=re.sub(r'#include <minecraft:(\w+)\.glsl>',lambda m:INC[m[1]],s);s=re.sub(r'layout\s*\(location\s*=\s*\d+\)\s*','',s)
    if f.endswith('.vsh'):s=re.sub(r'gl_Position = vec4\(clip\.xy, 0\.0, clip\.w\);.*','gl_Position = vec4(clip.xy, clip.w * 0.99999, clip.w);',s)
    return s
AT={'sky':['Position'],'meteor_core':['Position','UV0','Color','Normal']}
for ns,fr,ve,al,de in [('dedsafio4remake','rift_sky','rift_sky','',''),('hombrosafio','ritual_sky','orbit_sky','',''),('hombrosafio','mission_pedestal_sky','orbit_sky','',''),('hombrosafio','orbit_sky','orbit_sky','',''),('hombrosafio','limbo_sky','orbit_sky','',''),('hombrosafio','ritual_fx','ritual_fx','',''),('hombrosafio','ritual_fx','ritual_fx','_additive','\n#define OIT_ADDITIVE'),('hombrosafio','mission_pedestal_fx','ritual_fx','',''),('hombrosafio','mission_pedestal_fx','ritual_fx','_additive','\n#define OIT_ADDITIVE'),('hombrosafio','meteor_trail','meteor_trail','','\n#define OIT_ADDITIVE'),('hombrosafio','tornado_vortex','tornado_vortex','',''),('hombrosafio','meteor_core','meteor_core','','')]:
    d=R+f'assets/{ns}/shaders/core/';o=O+f'assets/{ns}/shaders/core/';a=sombra(o+ve+'.vsh');b=sombra(o+fr+'.fsh',de);n=fr+al
    w(d+n+'.fsh',b);w(d+ve+'.vsh',a)
    at=next((v for k,v in AT.items() if fr.endswith(k)),['Position','UV0','Color']);us=[]
    for k,(t,c) in UN.items():
        if re.search(r'uniform \w+ '+k+';',a+b):us.append({'name':k,'type':t,'count':c,'values':[1.0 if t=='matrix4x4' and i%5==0 else 0.0 if t=='matrix4x4' or k!='ColorModulator' else 1.0 for i in range(c)]})
    w(d+n+'.json',{'vertex':f'{ns}:{ve}','fragment':f'{ns}:{n}','attributes':at,'samplers':[{'name':x} for x in sorted(set(re.findall(r'uniform sampler2D (\w+);',b)))],'uniforms':us})

# ---- capas de bloque, modelos por modo
from PIL import Image
def texturas(m,v=None):
    v=v or {};T={}
    while m:
        ns,_,q=ID(m).partition(':');f=R+f'assets/{ns}/models/{q}.json'
        if not os.path.exists(f):break
        j=L(f);T={**j.get('textures',{}),**T};m=j.get('parent')
    return [x for x in T.values() if not x.startswith('#')]
CAP={}
for f in glob.glob(R+'assets/*/blockstates/*.json'):
    ns=f.split('/')[-3];n=os.path.basename(f)[:-5];c=0
    for m in set(re.findall(r'"model"\s*:\s*"([^"]+)"',open(f).read())):
        for t in texturas(m):
            a,_,b=ID(t).partition(':');g=R+f'assets/{a}/textures/{b}.png'
            if os.path.exists(g):
                im=Image.open(g).convert('RGBA');h=im.getchannel('A').histogram();tot=sum(h)
                if sum(h[1:255])>tot*.02:c=max(c,2)
                elif sum(h[:255]):c=max(c,1)
            elif a=='minecraft' and re.search('glass|leaves|grass$|fern|vine|sapling',b):c=max(c,1)
    if c:CAP[f'{ns}:{n}']='translucido' if c==2 else 'recorte'
w(R+'assets/hombrosafio/capas.json',CAP);print('capas',collections.Counter(CAP.values()))
MOD={}
for k,m in ESP.items():
    md={};r=m
    if m['type'].endswith('select'):
        for c in m['cases']:
            if 'using_item' in json.dumps(c['model']) or c['model']['type']!='minecraft:model':r=m
            for x in ([c['when']] if isinstance(c['when'],str) else c['when']):
                if x!='on_shelf':md[x]=hoja(c['model'])
        r=m['fallback']
    a=r['on_false'] if r['type'].endswith('condition') else r;b=r['on_true'] if r['type'].endswith('condition') else r
    MOD[k]={'modos':md,'quieto':hoja(a),'usando':hoja(b)}
w(R+'assets/hombrosafio/modos.json',MOD);print(json.dumps(MOD)[:1500])
SU=sorted({f'{n}' for n in re.findall(r'(?:armed|model|weapon)\w*\(\w+, \w+, "([\w/]+)"',open('/home/claude/w/h121t/src/main/java/ar/hombrosafio/dungeon/CryptArmaments.java').read())})
w(R+'assets/hombrosafio/sueltos.json',{'modelos':[f'hombrosafio:item/{x}' for x in SU if os.path.exists(R+f'assets/hombrosafio/models/item/{x}.json')]+['minecraft:item/air'] if 0 else [f'hombrosafio:item/{os.path.basename(f)[:-5]}' for f in glob.glob(R+'assets/hombrosafio/models/item/crypt_*.json')]})
# ---- objetos que la 26 dibujaba con modelos especiales
def _ped():
    B=R+'assets/hombrosafio/models/block/daily_mission_pedestal_';lo=L(B+'lower.json');up=L(B+'upper.json');E=list(lo['elements'])
    for e in up['elements']:
        e=json.loads(json.dumps(e));e['from'][1]+=16;e['to'][1]+=16
        if 'rotation' in e:e['rotation']['origin'][1]+=16
        e['to'][1]=min(32,e['to'][1]);e['from'][1]=min(31.99,e['from'][1]);E.append(e)
    d={k:{'rotation':r,'translation':t,'scale':[s]*3} for k,r,t,s in [('gui',[30,225,0],[0,-3.5,0],.42),('ground',[0,0,0],[0,2,0],.22),('fixed',[0,180,0],[0,-4,0],.45),('thirdperson_righthand',[75,45,0],[0,1.5,0],.28),('thirdperson_lefthand',[75,315,0],[0,1.5,0],.28),('firstperson_righthand',[0,45,0],[0,-1,0],.3),('firstperson_lefthand',[0,225,0],[0,-1,0],.3)]}
    T=dict(lo['textures']);T.update(L(R+'assets/hombrosafio/models/block/chip_exchange_pedestal_lower.json').get('textures',{}))
    w(R+'assets/hombrosafio/models/item/chip_exchange_pedestal.json',{'gui_light':'side','textures':T,'elements':E,'display':d})
_ped()
w(R+'assets/hombrosafio/models/item/liquid_fat.json',{'parent':'minecraft:item/honey_bottle'})
w(R+'assets/hombrosafio/models/item/leviatan_canoe.json',{'parent':'minecraft:item/dark_oak_boat'})
_f=R+'assets/hombrosafio/models/item/comerciante_apagado.json';_j=L(_f);_j['parent']='builtin/entity';_j['gui_light']='side';w(_f,_j)
_j=L(R+'assets/hombrosafio/modos.json')
for k in('hombrosafio:chip_exchange_pedestal','hombrosafio:comerciante_apagado'):_j.pop(k,None)
w(R+'assets/hombrosafio/modos.json',_j)
HU={}
for f in glob.glob(R+'assets/*/models/item/*.json'):
    p=str(L(f).get('parent',''))
    if p.startswith('minecraft:item/') and p.endswith('_spawn_egg'):HU[f.split('/')[-4]+':'+os.path.basename(f)[:-5]]=p[15:]
for k,p in HU.items():
    a,b=k.split(':');w(R+f'assets/{a}/models/item/{b}.json',{'parent':'minecraft:item/template_spawn_egg'})
w(R+'assets/hombrosafio/huevos.json',HU);print('huevos',len(HU))
_i=Image.open(R+'assets/hombrosafio/textures/entity/limbo_ghost_nexo_white.png').convert('RGBA');_i.putdata([(int(r*.16),int(g*.14),int(b*.2),a) for r,g,b,a in _i.getdata()]);_i.save(R+'assets/hombrosafio/textures/entity/limbo_ghost_nexo_black.png')
