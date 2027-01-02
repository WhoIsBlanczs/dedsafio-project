import re
def comun(s):
    s=s.replace('net.minecraft.resources.Identifier','net.minecraft.resources.ResourceLocation');s=re.sub(r'\bIdentifier\b','ResourceLocation',s)
    s=s.replace('SpeleothemThickness','DripstoneThickness').replace('markPosForPostProcessing','markPosForPostprocessing')
    s=re.sub(r'\(Block\)\s*Blocks\.(CONCRETE|STAINED_GLASS|WOOL|TERRACOTTA|CARPET|BED|BANNER|CANDLE|CONCRETE_POWDER|STAINED_GLASS_PANE|GLAZED_TERRACOTTA)\.pick\(DyeColor\.(\w+)\)',r'Blocks.\2_\1',s)
    s=re.sub(r'\(Item\)\s*Items\.(\w+)\.pick\(DyeColor\.(\w+)\)',r'Items.\2_\1',s)
    s=re.sub(r'\.setId\((?:[^()]|\([^()]*\))*\)','',s)
    s=s.replace('.noCollision()','.noCollission()')
    s=re.sub(r'\bEntityTypes\b','EntityType',s)
    s=re.sub(r'import net\.minecraft\.world\.entity\.EntityType;\n(?=.*import net\.minecraft\.world\.entity\.EntityType;)','',s,flags=re.S)
    s=s.replace('net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput','net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries').replace('net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents','net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents').replace('CreativeModeTabEvents.modifyOutputEvent','ItemGroupEvents.modifyEntriesEvent').replace('(ModifyOutput)','(ModifyEntries)')
    return s
