J=$(ls *.jar|tr "\n" ":")
M=$(ls *.jar | grep -iE "minecraft|merged|common" | head -3)
for j in $M; do unzip -l $j 2>/dev/null | grep -E "shaders/(core/lightning|core/position_tex_color|core/rendertype_lightning|include/globals|include/dynamictransforms|include/projection)" ; done
for j in $M; do unzip -p $j assets/minecraft/shaders/core/position_tex_color.vsh 2>/dev/null; unzip -p $j assets/minecraft/shaders/core/position_tex_color.fsh 2>/dev/null; unzip -p $j assets/minecraft/shaders/include/globals.glsl 2>/dev/null; unzip -p $j assets/minecraft/shaders/include/dynamictransforms.glsl 2>/dev/null; unzip -p $j assets/minecraft/shaders/include/projection.glsl 2>/dev/null; done | head -120
