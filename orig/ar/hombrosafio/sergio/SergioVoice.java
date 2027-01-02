package ar.hombrosafio.sergio;

import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class SergioVoice implements VoicechatPlugin {
   private static final String CATEGORY = "sergio";
   private static final int RATE = 48000;
   private static final int MIN_SAMPLES = 19200;
   private static final int MAX_SAMPLES = 720000;
   private static final long SILENCE_MS = 650L;
   private static volatile VoicechatServerApi api;
   private static final Map<UUID, SergioVoice.Clip> CLIPS = new ConcurrentHashMap();
   private static final Map<UUID, AudioPlayer> PLAYING = new ConcurrentHashMap();
   private static ScheduledExecutorService flusher;

   static Set<UUID> activeSpeakers() {
      return Set.copyOf(CLIPS.keySet());
   }

   public String getPluginId() {
      return "hombrosafio_sergio";
   }

   public void registerEvents(EventRegistration events) {
      events.registerEvent(VoicechatServerStartedEvent.class, SergioVoice::started);
      events.registerEvent(VoicechatServerStoppedEvent.class, e -> stopped());
      events.registerEvent(MicrophonePacketEvent.class, SergioVoice::microphone);
   }

   private static void started(VoicechatServerStartedEvent event) {
      VoicechatServerApi server = event.getVoicechat();
      api = server;
      VolumeCategory category = server.volumeCategoryBuilder().setId("sergio").setName("Sergio").setDescription("La voz de Sergio, la nutria").build();
      server.registerVolumeCategory(category);
      if (flusher == null) {
         flusher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Hombrosafio-Sergio-Voz");
            t.setDaemon(true);
            return t;
         });
         flusher.scheduleWithFixedDelay(SergioVoice::flush, 200L, 150L, TimeUnit.MILLISECONDS);
      }
   }

   private static void stopped() {
      api = null;
      CLIPS.values().forEach(c -> c.decoder.close());
      CLIPS.clear();
      PLAYING.values().forEach(AudioPlayer::stopPlaying);
      PLAYING.clear();
   }

   private static void microphone(MicrophonePacketEvent event) {
      VoicechatConnection connection = event.getSenderConnection();
      VoicechatServerApi server = api;
      if (connection != null && server != null) {
         SergioConfig cfg = SergioConfig.get();
         if (cfg.voiceInput && cfg.hasModel()) {
            ServerPlayer player = connection.getPlayer();
            UUID id = player.getUuid();
            byte[] opus = ((MicrophonePacket)event.getPacket()).getOpusEncodedData();
            SergioVoice.Clip clip = (SergioVoice.Clip)CLIPS.get(id);
            if (clip == null) {
               Position pos = player.getPosition();
               if (opus.length == 0
                  || !SergioBrain.nearSergio(player.getServerLevel().getServerLevel(), pos.getX(), pos.getY(), pos.getZ(), cfg.voiceListenRadius, false)) {
                  return;
               }

               clip = new SergioVoice.Clip(server.createDecoder());
               CLIPS.put(id, clip);
            }

            synchronized (clip) {
               if (opus.length == 0) {
                  clip.last = 0L;
               } else {
                  clip.add(clip.decoder.decode(opus));
                  if (clip.length >= 720000) {
                     clip.last = 0L;
                  }
               }
            }
         }
      }
   }

   private static void flush() {
      long now = System.currentTimeMillis();

      for (Entry<UUID, SergioVoice.Clip> entry : CLIPS.entrySet()) {
         SergioVoice.Clip clip = (SergioVoice.Clip)entry.getValue();
         short[] done = null;
         synchronized (clip) {
            if (now - clip.last < 650L) {
               continue;
            }

            CLIPS.remove(entry.getKey(), clip);
            clip.decoder.close();
            if (clip.length >= 19200 && loud(clip.pcm, clip.length)) {
               done = Arrays.copyOf(clip.pcm, clip.length);
            }
         }

         if (done != null) {
            SergioBrain.onVoice((UUID)entry.getKey(), done);
         }
      }
   }

   private static boolean loud(short[] pcm, int length) {
      long sum = 0L;

      for (int i = 0; i < length; i++) {
         sum += (long)pcm[i] * pcm[i];
      }

      return Math.sqrt((double)sum / length) > 350.0;
   }

   static boolean stream(SergioEntity sergio, Supplier<short[]> frames) {
      return start(sergio, frames, null);
   }

   static void play(SergioEntity sergio, short[] audio) {
      start(sergio, null, audio);
   }

   private static boolean start(SergioEntity sergio, Supplier<short[]> frames, short[] audio) {
      VoicechatServerApi server = api;
      if (server == null) {
         return false;
      }

      AudioPlayer previous = (AudioPlayer)PLAYING.remove(sergio.getUUID());
      if (previous != null) {
         previous.stopPlaying();
      }

      EntityAudioChannel channel = server.createEntityAudioChannel(UUID.randomUUID(), server.fromEntity(sergio));
      if (channel == null) {
         return false;
      }

      channel.setCategory("sergio");
      channel.setDistance((float)SergioConfig.get().voiceSpeakDistance);
      OpusEncoder encoder = server.createEncoder();
      AudioPlayer player = frames != null ? server.createAudioPlayer(channel, encoder, frames) : server.createAudioPlayer(channel, encoder, audio);
      UUID id = sergio.getUUID();
      player.setOnStopped(() -> {
         encoder.close();
         PLAYING.remove(id, player);
      });
      PLAYING.put(id, player);
      player.startPlaying();
      return true;
   }

   private static final class Clip {
      final OpusDecoder decoder;
      short[] pcm = new short[96000];
      int length;
      long last = System.currentTimeMillis();

      Clip(OpusDecoder decoder) {
         this.decoder = decoder;
      }

      void add(short[] frame) {
         if (this.length + frame.length > this.pcm.length) {
            this.pcm = Arrays.copyOf(this.pcm, Math.max(this.pcm.length * 2, this.length + frame.length));
         }

         System.arraycopy(frame, 0, this.pcm, this.length, frame.length);
         this.length += frame.length;
         this.last = System.currentTimeMillis();
      }
   }
}
