J=$(ls *.jar|tr "\n" ":")
javap -p -c -cp "$J" net.minecraft.client.model.HumanoidModel | sed -n '/HumanoidModel(net.minecraft.client.model.geom.ModelPart, java.util.function.Function)/,/return/p' | grep -E "ldc|getChild|invoke"
