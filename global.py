# Cambios de forma que se hacen una sola vez sobre todo el codigo.
import re,os
S='src/main/java/'
ME=dict(SLOWNESS='MOVEMENT_SLOWDOWN',SPEED='MOVEMENT_SPEED',JUMP_BOOST='JUMP',STRENGTH='DAMAGE_BOOST',RESISTANCE='DAMAGE_RESISTANCE',NAUSEA='CONFUSION',HASTE='DIG_SPEED',MINING_FATIGUE='DIG_SLOWDOWN',INSTANT_DAMAGE='HARM',INSTANT_HEALTH='HEAL')
def params(t):
    o=[];n=0;c=''
    for x in t:
        if x in'<(':n+=1
        if x in'>)':n-=1
        if x==','and n==0:o.append(c.strip());c=''
        else:c+=x
    if c.strip():o.append(c.strip())
    return [(a.rsplit(' ',1)[0],a.rsplit(' ',1)[1]) for a in o]
def defi(s,nombre,tipos,f):
    "reescribe definiciones de metodo cuyo listado de tipos coincide"
    def r(m):
        try:ps=params(re.sub(r'\s+',' ',m[3]))
        except Exception:return m[0]
        if len(ps)!=len(tipos) or any(not a.split('.')[-1].endswith(b) for (a,_),b in zip(ps,tipos)):return m[0]
        return f(m,[n for _,n in ps])
    return re.sub(r'((?:public|protected|private)?\s*(?:final )?[\w.<>?, ]+?)\b('+nombre+r')\(((?:[^()]|\([^()]*\))*?)\)\s*\{',r,s)
def hace(s,mix):
    for a,b in ME.items():s=s.replace('MobEffects.'+a+',','MobEffects.'+b+',').replace('MobEffects.'+a+')','MobEffects.'+b+')')
    s=s.replace('PushReaction.IMMOVEABLE','PushReaction.BLOCK').replace('PushReaction.IGNORE_ENTITY','PushReaction.IGNORE').replace('Blocks.IRON_CHAIN','Blocks.CHAIN').replace('SpeleothemThickness','DripstoneThickness')
    s=re.sub(r'\bBlocks\.(CONCRETE|DYED_TERRACOTTA|WOOL|CARPET|STAINED_GLASS|STAINED_GLASS_PANE|GLAZED_TERRACOTTA|CONCRETE_POWDER|BED|BANNER|DYED_CANDLE)\b',r'ar.hombrosafio.compat.P.\1',s)
    s=re.sub(r'new DustParticleOptions\(','ar.hombrosafio.compat.P.polvo(',s);s=re.sub(r'new DustColorTransitionOptions\(','ar.hombrosafio.compat.P.polvo(',s)
    s=s.replace('InteractionResult.TRY_WITH_EMPTY_HAND','ar.hombrosafio.compat.P.MANO_VACIA').replace('InteractionResult.SUCCESS_SERVER','InteractionResult.SUCCESS')
    s=s.replace('Commands.hasPermission(','ar.hombrosafio.compat.P.hasPermission(')
    s=re.sub(r'new ServerBossEvent\(\s*(?:UUID\.randomUUID\(\)|Mth\.createInsecureUUID\([^,]*\)),\s*','new ServerBossEvent(',s)
    s=re.sub(r'\bextends SavedData\b','extends ar.hombrosafio.compat.SavedData26',s)
    s=re.sub(r'((?:\w+\.)?\w+(?:\.\w+\(\))*)\.getDataStorage\(\)\.computeIfAbsent\(',r'ar.hombrosafio.compat.P.dato(\1.getDataStorage(), ',s)
    s=re.sub(r'((?:\w+\.)?\w+(?:\.\w+\(\))*)\.getDataStorage\(\)\.get\(',r'ar.hombrosafio.compat.P.datoSiHay(\1.getDataStorage(), ',s)
    s=re.sub(r'\bContainerInput\b','ClickType',s).replace('net.minecraft.world.inventory.ContainerInput','net.minecraft.world.inventory.ClickType')
    s=re.sub(r'\bExtendedMenuType\b','ExtendedScreenHandlerType',s);s=re.sub(r'\bExtendedMenuProvider\b','ExtendedScreenHandlerFactory',s);s=s.replace('fabric.api.menu.v1','fabric.api.screenhandler.v1')
    s=re.sub(r'\bTeamColor\b','ChatFormatting',s);s=re.sub(r'import net\.minecraft\.[\w.]+\.ChatFormatting;','import net.minecraft.ChatFormatting;',s)
    s=re.sub(r'\bTeleportTransition\b','DimensionTransition',s).replace('FabricCreativeModeTab','FabricItemGroup').replace('com.geckolib.','software.bernie.geckolib.')
    s=s.replace('org.jspecify.annotations.Nullable','org.jetbrains.annotations.Nullable')
    if mix:s=re.sub(r'\((?!Object\))([A-Z][\w.]*)\)\s*this\b(?!\.)',r'(\1)(Object)this',s)
    # firmas
    N='((net.minecraft.server.level.ServerLevel)this.level())'
    s=defi(s,'hurtServer',['ServerLevel','DamageSource','float'],lambda m,n:f'{m[1]}hurt(DamageSource {n[1]}, float {n[2]}) {{\n      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel {n[0]})) return false;')
    s=re.sub(r'super\.hurtServer\(\s*[^,()]+(?:\([^()]*\))?,\s*','super.hurt(',s)
    s=defi(s,'doHurtTarget',['ServerLevel','Entity'],lambda m,n:f'{m[1]}doHurtTarget(Entity {n[1]}) {{\n      net.minecraft.server.level.ServerLevel {n[0]} = {N};')
    s=re.sub(r'super\.doHurtTarget\(\s*[^,()]+(?:\([^()]*\))?,\s*','super.doHurtTarget(',s)
    s=defi(s,'customServerAiStep',['ServerLevel'],lambda m,n:f'{m[1]}customServerAiStep() {{\n      net.minecraft.server.level.ServerLevel {n[0]} = {N};');s=re.sub(r'super\.customServerAiStep\([^()]*(?:\([^()]*\))?[^()]*\)','super.customServerAiStep()',s)
    s=defi(s,'isInvulnerableTo',['ServerLevel','DamageSource'],lambda m,n:f'{m[1]}isInvulnerableTo(DamageSource {n[1]}) {{');s=re.sub(r'super\.isInvulnerableTo\(\s*[^,()]+,\s*','super.isInvulnerableTo(',s)
    be='extends BlockEntity' in s or 'BlockEntity ' in s and 'loadAdditional' in s
    for a,T in(('addAdditionalSaveData','ValueOutput'),('readAdditionalSaveData','ValueInput')):
        s=defi(s,a,[T],lambda m,n:f'{m[1].replace('protected','public')}{a}(net.minecraft.nbt.CompoundTag {n[0]}$) {{\n      {T} {n[0]} = new {T}({n[0]}$, this.registryAccess());');s=re.sub(r'super\.'+a+r'\((\w+)\)',r'super.'+a+r'(\1$)',s)
    for a,T in(('saveAdditional','ValueOutput'),('loadAdditional','ValueInput')):
        s=defi(s,a,[T],lambda m,n:f'{m[1]}{a}(net.minecraft.nbt.CompoundTag {n[0]}$, net.minecraft.core.HolderLookup.Provider r$) {{\n      {T} {n[0]} = new {T}({n[0]}$, r$);');s=re.sub(r'super\.'+a+r'\((\w+)\)',r'super.'+a+r'(\1$, r$)',s)
    s=defi(s,'appendHoverText',['ItemStack','TooltipContext','TooltipDisplay','Consumer<Component>','TooltipFlag'],lambda m,n:f'{m[1]}appendHoverText(ItemStack {n[0]}, TooltipContext {n[1]}, java.util.List<Component> {n[3]}$, TooltipFlag {n[4]}) {{\n      Consumer<Component> {n[3]} = {n[3]}$::add;');s=re.sub(r'super\.appendHoverText\((\w+), (\w+), \w+, (\w+), (\w+)\)',r'super.appendHoverText(\1, \2, \3$, \4)',s)
    s=defi(s,'inventoryTick',['ItemStack','ServerLevel','Entity','EquipmentSlot'],lambda m,n:f'{m[1]}inventoryTick(ItemStack {n[0]}, net.minecraft.world.level.Level l$, Entity {n[2]}, int i$, boolean b$) {{\n      if (!(l$ instanceof net.minecraft.server.level.ServerLevel {n[1]})) return;\n      EquipmentSlot {n[3]} = b$ ? EquipmentSlot.MAINHAND : {n[2]} instanceof net.minecraft.world.entity.LivingEntity v$ && v$.getOffhandItem() == {n[0]} ? EquipmentSlot.OFFHAND : null;');s=re.sub(r'super\.inventoryTick\((\w+), (\w+), (\w+), (\w+)\)',r'super.inventoryTick(\1, \2, \3, i$, b$)',s)
    if not mix:
        s=defi(s,'use',['Level','Player','InteractionHand'],lambda m,n:f'public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level {n[0]}, Player {n[1]}, InteractionHand {n[2]}) {{\n      return ar.hombrosafio.compat.P.usar(this.use26({n[0]}, {n[1]}, {n[2]}), {n[1]}, {n[2]});\n   }}\n\n   public InteractionResult use26(Level {n[0]}, Player {n[1]}, InteractionHand {n[2]}) {{' if 'InteractionResult' in m[1] else m[0]);s=re.sub(r'super\.use\(([^()]*)\)',r'super.use(\1).getResult()',s)
        s=defi(s,'useItemOn',['ItemStack','BlockState','Level','BlockPos','Player','InteractionHand','BlockHitResult'],lambda m,n:f'protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack {n[0]}, BlockState {n[1]}, Level {n[2]}, BlockPos {n[3]}, Player {n[4]}, InteractionHand {n[5]}, BlockHitResult {n[6]}) {{\n      return ar.hombrosafio.compat.P.bloque(this.useItemOn26({", ".join(n)}));\n   }}\n\n   private InteractionResult useItemOn26(ItemStack {n[0]}, BlockState {n[1]}, Level {n[2]}, BlockPos {n[3]}, Player {n[4]}, InteractionHand {n[5]}, BlockHitResult {n[6]}) {{')
        s=defi(s,'entityInside',['BlockState','Level','BlockPos','Entity','InsideBlockEffectApplier','boolean'],lambda m,n:f'{m[1]}entityInside(BlockState {n[0]}, Level {n[1]}, BlockPos {n[2]}, Entity {n[3]}) {{');s=re.sub(r'super\.entityInside\((\w+), (\w+), (\w+), (\w+), \w+, \w+\)',r'super.entityInside(\1, \2, \3, \4)',s)
        s=defi(s,'updateShape',['BlockState','LevelReader','ScheduledTickAccess','BlockPos','Direction','BlockPos','BlockState','RandomSource'],lambda m,n:f'{m[1]}updateShape(BlockState {n[0]}, Direction {n[4]}, BlockState {n[6]}, net.minecraft.world.level.LevelAccessor {n[1]}, BlockPos {n[3]}, BlockPos {n[5]}) {{\n      net.minecraft.world.level.LevelAccessor {n[2]} = {n[1]};');s=re.sub(r'super\.updateShape\((\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+), (\w+)\)',r'super.updateShape(\1, \5, \7, \2, \4, \6)',s)
    s=re.sub(r'UseItemCallback\.EVENT\s*\.register\(\s*(?:\(UseItemCallback\))?',r'UseItemCallback.EVENT.register(ar.hombrosafio.compat.P.Usar.class == null ? null : ',s) if False else s
    return s
for r,d,f in os.walk(S):
    for n in f:
        p=os.path.join(r,n)
        if '/compat/' in p:continue
        s=open(p).read();t=hace(s,'@Mixin' in s)
        if t!=s:open(p,'w').write(t)
