package ar.hombrosafio.missions;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.ValueOutput;
import ar.hombrosafio.compat.ValueInput;
import ar.hombrosafio.compat.EntitySpawnReason;
import com.mojang.math.Transformation;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BillboardConstraints;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MissionPedestalEntity extends BlockEntity {
   private UUID label;
   private int ticks;

   public MissionPedestalEntity(BlockPos pos, BlockState state) {
      super(DailyMissions.PEDESTAL_TYPE, pos, state);
   }

   public static String tag(BlockPos pos) {
      return "hs_daily_mission_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
   }

   public void tick(ServerLevel level) {
      if (++this.ticks % 20 == 0) {
         DailyMissions.PEDESTAL.ensureUpper(level, this.worldPosition);
         TextDisplay text = (this.label == null ? null : level.getEntity(this.label)) instanceof TextDisplay d
               && P.entityTags(d).contains(tag(this.worldPosition))
            ? d
            : null;
         if (text == null) {
            if (this.label != null && this.ticks < 60) {
               return;
            }

            List<TextDisplay> existing = level.getEntitiesOfClass(
               TextDisplay.class, new AABB(this.worldPosition).inflate(3.0), e -> P.entityTags(e).contains(tag(this.worldPosition))
            );
            if (!existing.isEmpty()) {
               text = (TextDisplay)existing.getFirst();

               for (int i = 1; i < existing.size(); i++) {
                  ((TextDisplay)existing.get(i)).discard();
               }
            } else {
               text = (TextDisplay)ar.hombrosafio.compat.P.create(EntityType.TEXT_DISPLAY, level, EntitySpawnReason.COMMAND);
               text.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 3.15, this.worldPosition.getZ() + 0.5);
               text.setBillboardConstraints(BillboardConstraints.CENTER);
               text.setBackgroundColor(0);
               text.setLineWidth(400);
               text.setFlags((byte)1);
               text.setBrightnessOverride(new Brightness(15, 15));
               text.setViewRange(0.7F);
               text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.8F), new Quaternionf()));
               text.addTag(tag(this.worldPosition));
               text.addTag("hs_daily_mission_label");
               level.addFreshEntity(text);
            }

            this.label = text.getUUID();
            this.setChanged();
         }

         if (text.getX() != this.worldPosition.getX() + 0.5
            || text.getY() != this.worldPosition.getY() + 3.15
            || text.getZ() != this.worldPosition.getZ() + 0.5) {
            text.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 3.15, this.worldPosition.getZ() + 0.5);
         }

         int active = DailyMissionData.get(level.getServer()).activeMissions().size();
         String name = "Entrega de misiones\n" + (active == 0 ? "Sin misiones activas" : (active == 1 ? "1 misión activa" : active + " misiones activas"));
         if (!text.getText().getString().equals(name)) {
            text.setText(Component.literal(name).withColor(10415577));
         }

         if (this.ticks % 200 == 0) {
            UUID keep = text.getUUID();

            for (TextDisplay extra : level.getEntitiesOfClass(
               TextDisplay.class, new AABB(this.worldPosition).inflate(3.0), e -> P.entityTags(e).contains(tag(this.worldPosition)) && !e.getUUID().equals(keep)
            )) {
               extra.discard();
            }
         }
      }
   }

   public static void removeLabel(ServerLevel level, BlockPos pos) {
      for (TextDisplay text : level.getEntitiesOfClass(TextDisplay.class, new AABB(pos).inflate(3.0), e -> P.entityTags(e).contains(tag(pos)))) {
         text.discard();
      }
   }

   protected void saveAdditional(net.minecraft.nbt.CompoundTag out$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueOutput out = new ValueOutput(out$, r$);
      super.saveAdditional(out$, r$);
      if (this.label != null) {
         out.putString("Label", this.label.toString());
      }
   }

   protected void loadAdditional(net.minecraft.nbt.CompoundTag in$, net.minecraft.core.HolderLookup.Provider r$) {
      ValueInput in = new ValueInput(in$, r$);
      super.loadAdditional(in$, r$);

      try {
         this.label = UUID.fromString(in.getStringOr("Label", ""));
      } catch (IllegalArgumentException ignored) {
         this.label = null;
      }
   }
}
