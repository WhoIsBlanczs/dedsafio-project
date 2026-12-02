J=$(ls *.jar|tr "\n" ":")
javap -cp "$J" com.mojang.blaze3d.systems.SamplerCache 2>&1 | head -20
javap -cp "$J" net.minecraft.client.renderer.texture.TextureContents 2>&1 | head
