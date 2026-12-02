J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" com.mojang.blaze3d.systems.SamplerCache | grep -E "public"
javap -p -cp "$J" net.minecraft.client.renderer.texture.TextureContents | grep -E "public|record"
