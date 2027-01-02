import re,os,json,shutil,glob
S='/tmp/vf/p21/';O='/tmp/rbn/';D='src/main/java/';R='src/main/resources/'
shutil.rmtree('src',ignore_errors=True)
def w(p,t):
    os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'w').write(t)
# ---------- codigo de terreno
G='limbo/LimboLayout limbo/LimboExterior limbo/LimboOcean limbo/LimboExitRoom limbo/LimboChunkGenerator jurasico/JurassicLandmarks jurasico/JurassicTerrain jurasico/JurassicZiggurat jurasico/JurassicChunkGenerator space/ThalassaChunkGenerator space/ThalassaTerrain space/GlebaChunkGenerator space/GlebaTerrain'.split()
def comun(s):
    s=s.replace('net.minecraft.resources.Identifier','net.minecraft.resources.ResourceLocation');s=re.sub(r'\bIdentifier\b','ResourceLocation',s)
    s=s.replace('SpeleothemThickness','DripstoneThickness')
    s=re.sub(r'\(Block\)Blocks\.CONCRETE\.pick\(DyeColor\.(\w+)\)',r'Blocks.\1_CONCRETE',s);s=re.sub(r'\(Block\)Blocks\.STAINED_GLASS\.pick\(DyeColor\.(\w+)\)',r'Blocks.\1_STAINED_GLASS',s)
    s=s.replace('markPosForPostProcessing','markPosForPostprocessing')
    s=s.replace('.isSolidRender()','.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)')
    return s
for g in G:
    s=comun(open(S+'ar/hombrosafio/'+g+'.java').read())
    if 'extends ChunkGenerator' in s:
        s=s.replace('extends ChunkGenerator','extends ar.hombrosafio.Generador').replace('import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;\n','').replace(', SamplerContext c)',')')
        s=re.sub(r'public CompletableFuture<ChunkAccess> buildTerrain\([^)]*\)',"public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk)",s)
        s=re.sub(r'\b(random|r)\.seed\(\)','this.seed()',s)
        if 'originalTerrain' in s:
            i=s.index('   public static ChunkAccess originalTerrain');j=s.index('\n   }\n',i)+6;s=s[:i]+s[j:]
    s=re.sub(r'(?<![\w.])(this\.)?(c|chunk|level)\.setBlockState\(',lambda m:f'ar.hombrosafio.Generador.pon({(m[1] or "")+m[2]}, ',s)
    w(D+'ar/hombrosafio/'+g+'.java',s)
# ---------- arboles del Jurasico
for c in 'AraucariaFoliagePlacer AraucariaTrunkPlacer SequoiaFoliagePlacer SequoiaTrunkPlacer ModFoliagePlacers ModTrunkPlacers'.split():
    s=comun(open(S+f'com/nahuel/hombroafio/worldgen/{c}.java').read())
    s=re.sub(r'^import .*(WorldGenLevel|TreeFeature);\n','',s,flags=re.M).replace('TreeFeature treeFeature','TreeConfiguration treeFeature').replace('WorldGenLevel level','LevelSimulatedReader level').replace('placeBelowTrunkBlock(','setDirtAt(')
    s=re.sub(r'^import com\.nahuel\.hombroafio\.HombroafioMod;\n','',s,flags=re.M);s=re.sub(r'      HombroafioMod\.LOGGER.*\n','',s)
    s=re.sub(r'new (FoliagePlacerType|TrunkPlacerType)\(',r'new \1<>(',s)
    s=s.replace(';\n\nimport',';\n\nimport net.minecraft.world.level.LevelSimulatedReader;\nimport net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;\nimport',1)
    w(D+f'com/nahuel/hombroafio/worldgen/{c}.java',s)
# ---------- nombres registrados
src=open('mano/Contenido.java').read()
H=re.findall(r'"([a-z_]+)"',src.split('// BLOQUES')[1].split('// FIN BLOQUES')[0]);H=[h for h in dict.fromkeys(H) if os.path.exists(O+f'assets/hombrosafio/blockstates/{h}.json')]
A=[f[:-5] for f in os.listdir(O+'assets/hombroafio/blockstates')]
IT=[x for x in re.findall(r'"([a-z_]+)"',src.split('// OBJETOS')[1].split('// FIN OBJETOS')[0]) if x!='anc']
for f in glob.glob('mano/*.java'):
    t=open(f).read();p=re.search(r'package ([\w.]+);',t)[1].replace('.','/');w(D+p+'/'+os.path.basename(f),t)
for f in glob.glob('mano/res/**',recursive=True):
    if os.path.isfile(f):w(R+os.path.relpath(f,'mano/res'),open(f).read())
# ---------- recursos
hecho=set()
def copia(rel):
    if rel in hecho:return
    hecho.add(rel);a=O+rel
    if not os.path.exists(a):print('falta',rel);return
    os.makedirs(os.path.dirname(R+rel),exist_ok=True);shutil.copy(a,R+rel)
    if os.path.exists(a+'.mcmeta'):shutil.copy(a+'.mcmeta',R+rel+'.mcmeta')
    if rel.endswith('.json'):
        raw=open(a).read();j=json.loads(raw)
        def tex(v):
            if isinstance(v,dict):
                if 'sprite' in v:v=v['sprite']
                else:return
            ns,_,p=v.rpartition(':')
            if ns in('hombrosafio','hombroafio'):copia(f'assets/{ns}/textures/{p}.png')
        for v in (j.get('textures') or {}).values():
            if not str(v).startswith('#'):tex(v)
        if any(isinstance(v,dict) for v in (j.get('textures') or {}).values()):
            j['textures']={k:(v['sprite'] if isinstance(v,dict) else v) for k,v in j['textures'].items()};json.dump(j,open(R+rel,'w'))
        for m in re.findall(r'"(?:model|parent)"\s*:\s*"(hombro\w+):([\w/]+)"',raw):copia(f'assets/{m[0]}/models/{m[1]}.json')
for ns,L in(('hombrosafio',H+IT),('hombroafio',A)):
    for n in L:
        bs=f'assets/{ns}/blockstates/{n}.json'
        if os.path.exists(O+bs):copia(bs)
        i=O+f'assets/{ns}/items/{n}.json'
        if os.path.exists(i):
            t=open(i).read();m=re.search(r'"model"\s*:\s*"(?:(\w+):)?([\w/]+)"',t)
            if m:
                a,b=m[1] or 'minecraft',m[2]
                if a.startswith('hombro'):copia(f'assets/{a}/models/{b}.json')
                if b!=f'item/{n}' or a!=ns:w(R+f'assets/{ns}/models/item/{n}.json',json.dumps({'parent':f'{a}:{b}'}))
        elif n in A or n in IT:print('sin item',n)
for t in('still','flow'):copia(f'assets/hombrosafio/textures/block/gleba_water_{t}.png')
K=[f'{ns}.{n}' for ns,L in(('hombrosafio',H+IT),('hombroafio',A)) for n in L]
for ns in('hombrosafio','hombroafio'):
    for f in glob.glob(O+f'assets/{ns}/lang/*.json'):
        j=json.load(open(f));j={k:v for k,v in j.items() if any(k in(f'block.{x}',f'item.{x}') for x in K)}
        if f.endswith(('es_es.json','es_mx.json','en_us.json','es_ar.json')):w(R+f'assets/{ns}/lang/'+os.path.basename(f),json.dumps(j,ensure_ascii=False,indent=1))
# ---------- dimensiones
def col(h):return int(h.lstrip('#')[-6:],16)
tiempo={'thalassa':13050,'space':18000,'red_planet':6000,'limbo':6000,'selva_ancestral':6000}
for f in glob.glob(O+'data/hombro*/dimension_type/*.json'):
    ns=f.split('/')[-3];n=os.path.basename(f)[:-5];j=json.load(open(f))
    q={'ultrawarm':False,'natural':False,'coordinate_scale':1.0,'has_skylight':j['has_skylight'],'has_ceiling':j['has_ceiling'],'ambient_light':0.9 if n=='space' else j['ambient_light'],'piglin_safe':False,'bed_works':False,'respawn_anchor_works':False,'has_raids':False,'logical_height':j['logical_height'],'min_y':j['min_y'],'height':j['height'],'infiniburn':j['infiniburn'],'effects':f'{ns}:{n}','monster_spawn_light_level':j['monster_spawn_light_level'],'monster_spawn_block_light_limit':j['monster_spawn_block_light_limit']}
    if n in tiempo:q['fixed_time']=tiempo[n]
    w(R+f'data/{ns}/dimension_type/{n}.json',json.dumps(q,indent=1))
for f in glob.glob(O+'data/hombro*/dimension/*.json'):
    t=open(f).read()
    if '/space' in f:t=t.replace('minecraft:the_void','hombrosafio:espacio')
    w(R+os.path.relpath(f,O),t)
w(R+'data/hombrosafio/worldgen/biome/espacio.json',json.dumps({'has_precipitation':False,'temperature':0.5,'downfall':0.0,'effects':{'fog_color':0x000206,'sky_color':0x000206,'water_color':0x3f76e4,'water_fog_color':0x050533},'spawners':{},'spawn_costs':{},'carvers':{},'features':[]}))
DT={'limbo':'hombrosafio/dimension_type/limbo','red_planet':'hombrosafio/dimension_type/red_planet','selva_ancestral':'hombrosafio/dimension_type/selva_ancestral','thalassa':'hombrosafio/dimension_type/thalassa','selva_jurasica':'hombroafio/dimension_type/jurassic','llanura_primitiva':'hombroafio/dimension_type/jurassic','pantano_cretacico':'hombroafio/dimension_type/jurassic'}
for f in glob.glob(O+'data/hombro*/worldgen/biome/*.json'):
    n=os.path.basename(f)[:-5];j=json.load(open(f));a={**json.load(open(O+'data/'+DT[n]+'.json'))['attributes'],**j['attributes']};g=lambda k,d:col(a.get('minecraft:visual/'+k,d))
    e={k:col(v) if str(v).startswith('#') else v for k,v in j['effects'].items()};e.update(fog_color=g('fog_color','#c0d8ff'),sky_color=g('sky_color','#78a7ff'),water_fog_color=g('water_fog_color','#050533'));e.setdefault('water_color',0x3f76e4)
    w(R+os.path.relpath(f,O),json.dumps({'has_precipitation':j['has_precipitation'],'temperature':j['temperature'],'downfall':j['downfall'],'effects':e,'spawners':{},'spawn_costs':{},'carvers':{'air':j['carvers']} if j['carvers'] else {},'features':j['features']},indent=1))
for f in glob.glob(O+'data/hombroafio/worldgen/feature/*.json'):
    j=json.load(open(f));n=os.path.basename(f)
    def prov(p):
        if 'type' in p:return p
        x={'Name':p['id']};pr={k:v for k,v in p.get('properties',{}).items() if k=='axis'}
        if pr:x['Properties']=pr
        return {'type':'minecraft:simple_state_provider','state':x}
    c={k:v for k,v in j.items() if k not in('type','below_trunk_provider')};c['trunk_provider']=prov(j['trunk_provider']);c['foliage_provider']=prov(j['foliage_provider']);c['dirt_provider']=prov({'id':'minecraft:dirt'});c['force_dirt']=False
    w(R+'data/hombroafio/worldgen/configured_feature/'+n,json.dumps({'type':j['type'],'config':c},indent=1))
    w(R+'data/hombroafio/worldgen/placed_feature/'+n,open(O+'data/hombroafio/worldgen/placed_feature/'+n).read())
# ---------- botin y etiquetas
REG={f'hombrosafio:{x}' for x in H+IT}|{f'hombroafio:{x}' for x in A}
def cond(c):
    if isinstance(c,list):return [x for y in c for x in cond(y)]
    if isinstance(c,str):
        if 'can_shear' in c:return [{'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}]
        if 'silk' in c:return [{'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}}]
        if 'shears' in c:return [{'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}]
        print('condicion',c);return []
    c=dict(c);c['condition']=c.pop('type',c.get('condition')).replace('match_block','block_state_property')
    if 'block_state' in c['condition'] and 'blocks' in c:c['block']=c.pop('blocks');c['properties']=c.pop('state')
    return [c]
def fun(m):
    L=m if isinstance(m,list) else [m];o=[]
    for x in L:
        x=dict(x);x['function']=x.pop('type',x.get('function'))
        if 'condition' in x:x['conditions']=cond(x.pop('condition'))
        if 'count' in x and isinstance(x['count'],dict):x['count']=num(x['count'])
        o.append(x)
    return o
def num(c):return c
def entr(e):
    e=dict(e)
    if e.get('type')=='minecraft:item' and e['name'].startswith('hombro') and e['name'] not in REG:return None
    if 'modifier' in e:e['functions']=fun(e.pop('modifier'))
    if 'condition' in e:e['conditions']=cond(e.pop('condition'))
    if 'children' in e:
        e['children']=[x for x in map(entr,e['children']) if x]
        if not e['children']:return None
    return e
def tabla(j):
    j=dict(j);P=[]
    for p in j.get('pools',[]):
        p=dict(p);p['entries']=[x for x in map(entr,p['entries']) if x]
        if 'modifier' in p:p['functions']=fun(p.pop('modifier'))
        if 'condition' in p:p['conditions']=cond(p.pop('condition'))
        if p['entries']:P.append(p)
    j['pools']=P
    if 'modifier' in j:j['functions']=fun(j.pop('modifier'))
    return j
for ns,L in(('hombrosafio',H),('hombroafio',A)):
    for n in L:
        f=O+f'data/{ns}/loot_table/blocks/{n}.json'
        if os.path.exists(f):w(R+f'data/{ns}/loot_table/blocks/{n}.json',json.dumps(tabla(json.load(open(f))),indent=1))
        elif 'water' not in n and n not in('limbo_exit','jurassic_portal') and 'landing' not in n:w(R+f'data/{ns}/loot_table/blocks/{n}.json',json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'{ns}:{n}'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}))
for f in glob.glob(O+'data/hombrosafio/loot_table/chests/**/*.json',recursive=True):
    if re.search('zigurat|thalassa',f):w(R+os.path.relpath(f,O),json.dumps(tabla(json.load(open(f))),indent=1))
for f in glob.glob(O+'data/minecraft/tags/block/**/*.json',recursive=True):
    v=[x for x in json.load(open(f))['values'] if isinstance(x,str) and x in REG]
    if v:w(R+os.path.relpath(f,O),json.dumps({'replace':False,'values':v},indent=1))
w(R+'data/minecraft/tags/fluid/water.json',json.dumps({'replace':False,'values':['hombrosafio:limbo_water','hombrosafio:flowing_limbo_water','hombrosafio:gleba_water','hombrosafio:flowing_gleba_water']}))
for f in('LICENSE-LGPL-3.0','COPYING-GPL-3.0'):shutil.copy(O+f,R+f)
print('bloques',len(H)+len(A),'objetos',len(IT),'archivos',len(hecho))
