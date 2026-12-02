J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" com.mojang.renderpearl.api.textures.GpuSampler 2>/dev/null | head -20
javap -p -cp "$J" com.mojang.blaze3d.systems.RenderSystem | grep -i "sampler" | head
javap -p -cp "$J" net.minecraft.client.renderer.texture.SimpleTexture net.minecraft.client.renderer.texture.ReloadableTexture | grep -iE "sampler|blur|TextureContents" | head
javap -p -cp "$J" net.minecraft.client.renderer.texture.AbstractTexture | head -30
javap -p -cp "$J" com.mojang.renderpearl.api.textures.FilterMode 2>/dev/null | head
