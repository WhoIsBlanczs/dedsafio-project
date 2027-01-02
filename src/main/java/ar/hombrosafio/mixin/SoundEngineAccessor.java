package ar.hombrosafio.mixin;

import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundEngine.class)
public interface SoundEngineAccessor {
   @Accessor("channelAccess")
   ChannelAccess hs$channels();

   @Accessor("instanceToChannel")
   Map<SoundInstance, ChannelHandle> hs$playing();
}
