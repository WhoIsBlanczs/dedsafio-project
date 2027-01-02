package ar.hombrosafio.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;

public final class JsonFiles {
   private JsonFiles() {
   }

   public static void writeAtomic(Path file, String text) throws IOException {
      if (file.getParent() != null) {
         Files.createDirectories(file.getParent(), new FileAttribute[0]);
      }

      Path temp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.writeString(temp, text, StandardCharsets.UTF_8, new OpenOption[0]);

      try {
         Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
      }
   }
}
