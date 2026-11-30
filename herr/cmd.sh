J=$(ls *.jar|tr "\n" ":")
javap -p -c -cp "$J" net.minecraft.client.model.HumanoidModel | grep -E "HumanoidModel\(|ldc|getChild" | head -40
