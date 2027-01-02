package ar.hombrosafio.team;

import java.util.ArrayList;
import java.util.List;

public final class TeamSafeStorage {
   public long red;
   public long green;
   public long blue;
   public List<String> items = new ArrayList();

   public boolean isEmpty() {
      return this.red == 0L && this.green == 0L && this.blue == 0L && (this.items == null || this.items.stream().noneMatch(s -> s != null && !s.isBlank()));
   }
}
