J=$(ls *.jar|tr "\n" ":")
javap -cp "$J" net.minecraft.client.renderer.rendertype.RenderType | grep -E "static|public" | head -20
javap -cp "$J" net.minecraft.client.renderer.rendertype.RenderSetup 2>/dev/null | grep -E "static|public" | head -20
javap -cp "$J" 'net.minecraft.client.renderer.rendertype.RenderSetup$RenderSetupBuilder' 2>/dev/null | grep public | head -30
javap -cp "$J" net.minecraft.client.renderer.rendertype.RenderTypes | grep -E "lightning|debugQuads|LIGHTNING" 
javap -p -c -cp "$J" net.minecraft.client.renderer.rendertype.RenderTypes | sed -n '/lambda.*lightning\|static {}/,+3p' | head -5
