# UNA sola vez: trae a src los archivos de cliente que faltan, con los cambios de forma.
import os,re,gzip,collections
S='src/main/java/'
import reglas
g=open('global.py').read().split("for r,d,f in os.walk(S)")[0];exec(g)
C={l.strip().replace('/','.').replace('$','.') for l in gzip.open('/tmp/salt/clases.gz','rt')};B=collections.defaultdict(list)
for c in C:B[c.split('.')[-1]].append(c)
CC={f[:-5] for f in os.listdir('compat_cliente')};CO={f[:-5] for f in os.listdir('compat')}
ALIAS={'FogRenderer':None}
FIJOS={'net.minecraft.client.renderer.rendertype.RenderType':'net.minecraft.client.renderer.RenderType','com.mojang.renderpearl.api.vertex.VertexFormat':'com.mojang.blaze3d.vertex.VertexFormat','net.minecraft.world.entity.player.PlayerSkin':'net.minecraft.client.resources.PlayerSkin','net.minecraft.client.model.object.projectile.TridentModel':'net.minecraft.client.model.TridentModel','net.minecraft.world.entity.projectile.arrow.ThrownTrident':'net.minecraft.world.entity.projectile.ThrownTrident','net.minecraft.util.Util':'net.minecraft.Util','net.minecraft.client.model.player.PlayerModel':'net.minecraft.client.model.PlayerModel','net.minecraft.client.model.monster.illager.IllagerModel':'net.minecraft.client.model.IllagerModel','net.minecraft.server.level.ParticleStatus':'net.minecraft.client.ParticleStatus','software.bernie.geckolib.cache.model.GeoBone':'software.bernie.geckolib.cache.object.GeoBone','software.bernie.geckolib.renderer.base.GeoRenderer':'software.bernie.geckolib.renderer.GeoRenderer','net.minecraft.world.inventory.ContainerInput':'net.minecraft.world.inventory.ClickType','net.minecraft.client.KeyMapping.Category':None,'net.minecraft.network.chat.FontDescription.Resource':None,'net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper':'net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper','net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry':'net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry'}
n=0
for r,_,fs in os.walk('orig'):
    for f in fs:
        o=os.path.join(r,f);p=os.path.relpath(o,'orig')
        if os.path.exists(S+p) or f in('LedgerModeratorPermissions.java','JurassicCreeperSpawnMixin.java') or '/mixin/' in p:continue
        s=hace(reglas.comun(open(o).read()),False)
        for i in re.findall(r'^import ([\w.]+);',s,re.M):
            k=i.split('.')[-1];nuevo=i
            if i in FIJOS:nuevo=FIJOS[i]
            elif i.startswith(('java','ar.','com.nahuel','com.alvaro')):continue
            elif k in CC and i.startswith(('net.','com.mojang','software.')) :nuevo='ar.hombrosafio.compat.cliente.'+k
            elif k in CO and i not in C:nuevo='ar.hombrosafio.compat.'+k
            if nuevo!=i:s=s.replace(f'import {i};\n',f'import {nuevo};\n' if nuevo else '')
        s=re.sub(r'\bextends Screen\b','extends ar.hombrosafio.compat.cliente.Pantalla',s);s=re.sub(r'\bextends AbstractContainerScreen<','extends ar.hombrosafio.compat.cliente.PantallaCofre<',s);s=re.sub(r'\bextends Button\b','extends ar.hombrosafio.compat.cliente.Boton',s)
        s=re.sub(r'\.gui\.screen\(\)','.screen',s);s=s.replace('.gui.setScreen(','.setScreen(').replace('.gui.hud.isHidden()','.options.hideGui').replace('.gui.hud.toggle()','.options.hideGui = !this.minecraft.options.hideGui').replace('.gui.hud.','.gui.').replace('KeyMappingHelper.registerKeyMapping','KeyBindingHelper.registerKeyBinding').replace('ModelLayerRegistry.registerModelLayer(','EntityModelLayerRegistry.registerModelLayer(')
        s=re.sub(r'public static final Resource (\w+) = new Resource\((.*)\);',r'public static final ResourceLocation \1 = \2;',s);s=re.sub(r'private static final Resource (\w+) = new Resource\((.*)\);',r'private static final ResourceLocation \1 = \2;',s)
        os.makedirs(os.path.dirname(S+p),exist_ok=True);open(S+p,'w').write(s);n+=1
print('traidos',n)
# armaduras: se les devuelve el dibujo
for p,R in(('com/nahuel/hombroafio/item/SulfurArmorItem','com.nahuel.hombroafio.item.client.SulfurArmorRenderer()'),('com/nahuel/hombroafio/item/DappledArmorItem','com.nahuel.hombroafio.item.client.DappledArmorRenderer()'),('ar/hombrosafio/SulfurArmorItem','ar.hombrosafio.SulfurArmorRenderer(MODELO)'),('ar/hombrosafio/MagicArmorItem','ar.hombrosafio.MagicArmorRenderer(MODELO)'),('ar/hombrosafio/jurasico/JungleArmorItem','ar.hombrosafio.jurasico.client.JungleArmorRenderer(MODELO)')):
    q=S+p+'.java';s=open(q).read();c=p.split('/')[-1];v='model' if 'String model' in s else 'piece'
    if 'createGeoRenderer' in s:continue
    s=s.replace('   public AnimatableInstanceCache getAnim','''   public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> consumer) {
      consumer.accept(new software.bernie.geckolib.animatable.client.GeoRenderProvider() {
         private net.minecraft.client.model.HumanoidModel<?> dibujo;

         public <T extends net.minecraft.world.entity.LivingEntity> net.minecraft.client.model.HumanoidModel<?> getGeoArmorRenderer(T who, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<T> original) {
            if (this.dibujo == null) {
               this.dibujo = new RR;
            }

            return this.dibujo;
         }
      });
   }

   public AnimatableInstanceCache getAnim'''.replace('RR',R.replace('MODELO',f'{c}.this.{v}')),1);open(q,'w').write(s)
