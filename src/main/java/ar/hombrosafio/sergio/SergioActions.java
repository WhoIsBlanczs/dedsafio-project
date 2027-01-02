package ar.hombrosafio.sergio;

import ar.hombrosafio.SpawnProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class SergioActions {
   static final Pattern TAG = Pattern.compile("<<\\s*([a-z_]+)\\s*(?::([^>]*))?>>", 2);
   static final int MAX_STEPS = 32;
   static final String PROMPT = "\nACCIONES EN EL JUEGO (OPCIONAL):\nPuedes hacer cosas en el mundo agregando al FINAL de tu respuesta una o más etiquetas así: <<accion:argumento>>.\nÚsalas SOLO cuando un jugador te pide algo que se puede hacer con ellas (o si tú lo decides por tu cuenta y tiene sentido). Las etiquetas no se ven en el chat.\n- <<seguir:NOMBRE>> empezar a seguir a ese jugador (usa el nombre exacto; si te dicen \"sigueme\", usa el nombre de quien te habla).\n- <<dejar_de_seguir>> dejar de seguir y quedarte quieto donde estás.\n- <<quedarse>> quedarte quieto en el lugar.\n- <<libre>> volver a pasear por tu cuenta.\n- <<venir>> caminar hasta quien te habla.\n- <<ir:NOMBRE>> caminar hasta ese jugador (una vez, sin seguirlo).\n- <<mover:DIRECCION:BLOQUES>> caminar esa cantidad de bloques (máximo 32). DIRECCION: norte, sur, este, oeste, adelante, atras, izquierda, derecha (adelante/atras/izquierda/derecha son desde el punto de vista de quien te habla).\n- <<colocar:ITEM>> o <<colocar:ITEM:DIRECCION>> colocar un bloque de tu inventario al lado tuyo (por defecto adelante tuyo).\n- <<tirar:ITEM:CANTIDAD>> tirarle ítems de tu inventario a quien te habla. <<tirar:todo>> para tirar todo.\n- <<saltar>> pegar un salto.\nITEM es el id del inventario (por ejemplo minecraft:oak_planks). Solo puedes colocar o tirar lo que tienes en tu inventario; si no lo tienes, dilo y no pongas la etiqueta.\nLos jugadores te dan cosas tirándotelas o haciéndote clic derecho con el ítem en la mano.\n";

   private SergioActions() {
   }

   static List<SergioActions.Action> parse(String raw) {
      List<SergioActions.Action> out = new ArrayList();
      if (raw == null) {
         return out;
      }

      Matcher m = TAG.matcher(raw);

      while (m.find() && out.size() < 4) {
         List<String> args = new ArrayList();
         if (m.group(2) != null) {
            for (String a : m.group(2).split(":")) {
               String t = a.strip();
               if (!t.isEmpty()) {
                  args.add(t);
               }
            }
         }

         if (args.size() >= 2 && ((String)args.get(0)).equalsIgnoreCase("minecraft")) {
            args.set(1, "minecraft:" + (String)args.get(1));
            args.remove(0);
         }

         out.add(new SergioActions.Action(m.group(1).toLowerCase(Locale.ROOT), args));
      }

      return out;
   }

   public static List<String> run(SergioEntity sergio, ServerPlayer speaker, String raw) {
      return run(sergio, speaker, parse(raw));
   }

   static String strip(String raw) {
      return raw == null ? null : TAG.matcher(raw).replaceAll("");
   }

   static List<String> run(SergioEntity sergio, ServerPlayer speaker, List<SergioActions.Action> actions) {
      List<String> complaints = new ArrayList();
      SergioConfig cfg = SergioConfig.get();
      if (!cfg.allowActions) {
         return complaints;
      }

      for (SergioActions.Action a : actions) {
         String fail = switch (a.name()) {
            case "seguir" -> {
               ServerPlayer target = a.args().isEmpty() ? speaker : player(sergio, (String)a.args().getFirst(), speaker);
               if (target == null) {
                  yield "a quien sigo we, no lo veo";
               } else {
                  sergio.follow(target);
                  yield null;
               }
            }
            case "dejar_de_seguir", "quedarse", "quieto" -> {
               sergio.stay();
               yield null;
            }
            case "libre" -> {
               sergio.free();
               yield null;
            }
            case "venir" -> {
               sergio.goTo(speaker.blockPosition());
               yield null;
            }
            case "ir" -> {
               ServerPlayer target = a.args().isEmpty() ? speaker : player(sergio, (String)a.args().getFirst(), speaker);
               if (target == null) {
                  yield "no se quien es ese we";
               } else {
                  sergio.goTo(target.blockPosition());
                  yield null;
               }
            }
            case "mover", "caminar" -> move(sergio, speaker, a.args());
            case "colocar", "poner" -> cfg.allowPlacing ? place(sergio, speaker, a.args()) : "no me dejan poner bloques we";
            case "tirar", "dar" -> toss(sergio, speaker, a.args());
            case "saltar" -> {
               sergio.getJumpControl().jump();
               yield null;
            }
            default -> null;
         };
         if (fail != null) {
            complaints.add(fail);
         }
      }

      return complaints;
   }

   private static ServerPlayer player(SergioEntity sergio, String name, ServerPlayer speaker) {
      String n = name.toLowerCase(Locale.ROOT).replace("@", "").strip();
      if (!n.equals("mi") && !n.equals("yo") && !n.equals("me")) {
         ServerPlayer partial = null;

         for (ServerPlayer p : ((ServerLevel)sergio.level()).players()) {
            if (!p.isSpectator() && !(p.distanceToSqr(sergio) > 4096.0)) {
               String pn = p.getName().getString().toLowerCase(Locale.ROOT);
               if (pn.equals(n)) {
                  return p;
               }

               if (partial == null && (pn.startsWith(n) || pn.contains(n))) {
                  partial = p;
               }
            }
         }

         return partial;
      } else {
         return speaker;
      }
   }

   private static String move(SergioEntity sergio, ServerPlayer speaker, List<String> args) {
      if (args.isEmpty()) {
         return "pa donde we";
      }

      Direction dir = direction((String)args.getFirst(), speaker, sergio);
      if (dir == null) {
         return "no entendi pa donde";
      }

      int steps = 5;
      if (args.size() > 1) {
         try {
            steps = Integer.parseInt(((String)args.get(1)).replaceAll("[^0-9]", ""));
         } catch (NumberFormatException var8) {
         }
      }

      steps = Math.clamp(steps, 1, 32);
      ServerLevel level = (ServerLevel)sergio.level();
      BlockPos target = sergio.blockPosition().relative(dir, steps);
      BlockPos ground = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, target);
      if (Math.abs(ground.getY() - sergio.getBlockY()) <= 6) {
         target = ground;
      }

      sergio.goTo(target);
      return null;
   }

   static Direction direction(String word, ServerPlayer speaker, SergioEntity sergio) {
      Direction facing = speaker != null ? speaker.getDirection() : sergio.getDirection();

      return switch (word.toLowerCase(Locale.ROOT).replace("á", "a").strip()) {
         case "norte", "north", "n" -> Direction.NORTH;
         case "sur", "south", "s" -> Direction.SOUTH;
         case "este", "east", "e" -> Direction.EAST;
         case "oeste", "west", "o", "w" -> Direction.WEST;
         case "adelante", "frente", "delante" -> facing;
         case "atras", "detras" -> facing.getOpposite();
         case "izquierda" -> facing.getCounterClockWise();
         case "derecha" -> facing.getClockWise();
         default -> null;
      };
   }

   private static String place(SergioEntity sergio, ServerPlayer speaker, List<String> args) {
      if (args.isEmpty()) {
         return "que pongo we";
      } else {
         int slot = findSlot(sergio, (String)args.getFirst());
         if (slot < 0) {
            return "no tengo " + ((String)args.getFirst()).replace("minecraft:", "").replace('_', ' ') + " we";
         } else {
            ItemStack stack = sergio.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof BlockItem blockItem)) {
               return "eso no es un bloque pendejo";
            } else {
               Direction dir = args.size() > 1 ? direction((String)args.get(1), speaker, sergio) : null;
               if (dir == null) {
                  dir = sergio.getDirection();
               }

               ServerLevel level = (ServerLevel)sergio.level();
               BlockState state = blockItem.getBlock().defaultBlockState();
               List<BlockPos> spots = new ArrayList();

               for (int dist = 1; dist <= 2; dist++) {
                  BlockPos base = sergio.blockPosition().relative(dir, dist);
                  spots.add(base);
                  spots.add(base.above());
                  spots.add(base.below());
               }

               for (BlockPos pos : spots) {
                  if (SpawnProtection.isSpawnArea(level, pos)) {
                     return "en el spawn no me dejan poner nada";
                  }

                  if (!sergio.getBoundingBox().intersects(new AABB(pos))
                     && level.getBlockState(pos).canBeReplaced()
                     && state.canSurvive(level, pos)
                     && level.isUnobstructed(state, pos, CollisionContext.empty())
                     && level.setBlock(pos, state, 3)) {
                     SoundType sound = state.getSoundType();
                     level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                     level.gameEvent(sergio, GameEvent.BLOCK_PLACE, pos);
                     stack.shrink(1);
                     sergio.getInventory().setChanged();
                     return null;
                  }
               }

               return "no hay lugar pa ponerlo";
            }
         }
      }
   }

   private static String toss(SergioEntity sergio, ServerPlayer speaker, List<String> args) {
      if (args.isEmpty()) {
         return "que te tiro we";
      }

      SimpleContainer inv = sergio.getInventory();
      Vec3 to = speaker.position().add(0.0, 1.0, 0.0);
      if (!((String)args.getFirst()).equalsIgnoreCase("todo")) {
         int slot = findSlot(sergio, (String)args.getFirst());
         if (slot < 0) {
            return "no tengo eso we";
         }

         int amount = 64;
         if (args.size() > 1) {
            try {
               amount = Integer.parseInt(((String)args.get(1)).replaceAll("[^0-9]", ""));
            } catch (NumberFormatException var9) {
            }
         }

         ItemStack stack = inv.getItem(slot);
         ItemStack out = inv.removeItemType(stack.getItem(), Math.max(1, amount));
         if (out.isEmpty()) {
            return "no tengo eso we";
         }

         BehaviorUtils.throwItem(sergio, out, to);
         return null;
      } else {
         if (inv.isEmpty()) {
            return "no tengo nada we, estoy pobre";
         }

         for (ItemStack s : inv.removeAllItems()) {
            BehaviorUtils.throwItem(sergio, s, to);
         }

         return null;
      }
   }

   private static int findSlot(SergioEntity sergio, String wanted) {
      String w = wanted.toLowerCase(Locale.ROOT).strip();
      String path = w.contains(":") ? w.substring(w.indexOf(58) + 1) : w;
      SimpleContainer inv = sergio.getInventory();
      int partial = -1;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty()) {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            String idPath = id.substring(id.indexOf(58) + 1);
            String name = s.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (id.equals(w) || idPath.equals(path) || name.equals(w)) {
               return i;
            }

            if (partial < 0 && (idPath.contains(path.replace(' ', '_')) || name.contains(w))) {
               partial = i;
            }
         }
      }

      return partial;
   }

   static String inventory(SergioEntity sergio) {
      List<String> items = new ArrayList();
      SimpleContainer inv = sergio.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty()) {
            items.add(BuiltInRegistries.ITEM.getKey(s.getItem()) + " x" + s.getCount() + " (" + s.getHoverName().getString() + ")");
         }
      }

      return items.isEmpty() ? "vacío" : String.join(", ", items);
   }

   record Action(String name, List<String> args) {
   }
}
