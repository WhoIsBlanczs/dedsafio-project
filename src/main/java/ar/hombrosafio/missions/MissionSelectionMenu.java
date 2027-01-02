package ar.hombrosafio.missions;

import ar.hombrosafio.missions.DailyMissionData.Claim;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class MissionSelectionMenu extends AbstractContainerMenu {
   private final Player owner;
   private final Level level;
   private final BlockPos pos;
   private final MissionSelectionMenu.Opening opening;
   private boolean active = true;

   public MissionSelectionMenu(int id, Inventory inventory, MissionSelectionMenu.Opening opening) {
      this(id, inventory, opening, null);
   }

   MissionSelectionMenu(int id, Inventory inventory, MissionSelectionMenu.Opening opening, BlockPos pos) {
      super(DailyMissions.SELECTION_MENU, id);
      this.owner = inventory.player;
      this.level = this.owner.level();
      this.opening = opening;
      this.pos = pos == null ? null : pos.immutable();
   }

   public MissionSelectionMenu.Opening opening() {
      return this.opening;
   }

   public boolean stillValid(Player player) {
      return this.active
         && player == this.owner
         && this.owner.level() == this.level
         && !(
            this.owner instanceof ServerPlayer p
               && (this.pos == null || !MissionRewards.atPedestal(p, this.pos) || this.opening.editor() && !MissionRewards.canEdit(p))
         );
   }

   public boolean clickMenuButton(Player player, int button) {
      if (player instanceof ServerPlayer p && this.stillValid(player) && p.containerMenu == this && button >= 0 && button < this.opening.choices().size()) {
         MissionSelectionMenu.Choice choice = (MissionSelectionMenu.Choice)this.opening.choices().get(button);
         DailyMissionData data = DailyMissionData.get(p.level().getServer());
         if (this.opening.editor()) {
            return MissionRewards.openEditor(p, this.pos, choice.id());
         }

         Claim claim = (Claim)data.claims
            .values()
            .stream()
            .filter(c -> c.player().equals(p.getUUID().toString()) && c.mission().equals(choice.id()) && c.submitted())
            .findFirst()
            .orElse(null);
         return claim != null && MissionRewards.openClaim(p, claim, this.pos);
      } else {
         return false;
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      return ItemStack.EMPTY;
   }

   public void clicked(int slot, int button, ContainerInput input, Player player) {
   }

   public void removed(Player player) {
      if (player == this.owner) {
         this.active = false;
         super.removed(player);
      }
   }

   public record Choice(String id, String title, int state) {
   }

   public record Opening(boolean editor, List<MissionSelectionMenu.Choice> choices) {
      public static final StreamCodec<RegistryFriendlyByteBuf, MissionSelectionMenu.Opening> CODEC = StreamCodec.of((buf, v) -> {
         buf.writeBoolean(v.editor());
         buf.writeVarInt(v.choices().size());

         for (MissionSelectionMenu.Choice choice : v.choices()) {
            buf.writeUtf(choice.id(), 64);
            buf.writeUtf(choice.title(), 160);
            buf.writeVarInt(choice.state());
         }
      }, buf -> {
         boolean editor = buf.readBoolean();
         int count = buf.readVarInt();
         if (count >= 0 && count <= 4096) {
            ArrayList<MissionSelectionMenu.Choice> choices = new ArrayList();

            for (int i = 0; i < count; i++) {
               choices.add(new MissionSelectionMenu.Choice(buf.readUtf(64), buf.readUtf(160), Math.clamp(buf.readVarInt(), 0, 2)));
            }

            return new MissionSelectionMenu.Opening(editor, choices);
         } else {
            throw new IllegalArgumentException("Invalid mission count");
         }
      });

      public Opening {
         choices = List.copyOf(choices);
         if (choices.size() > 4096) {
            throw new IllegalArgumentException("Too many missions");
         }
      }
   }
}
