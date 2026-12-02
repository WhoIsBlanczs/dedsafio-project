J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" com.mojang.blaze3d.platform.NativeImage | grep -E "static .*read|setPixel|getPixel|NativeImage\(" 
javap -p -c -cp "$J" com.mojang.blaze3d.platform.NativeImage | grep -n "PngInfo\|stbi_load" | head
