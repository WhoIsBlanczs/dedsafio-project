package ar.hombrosafio.auth;

import java.util.Locale;

public class AuthAccount {
   public String username;
   public String uuid;
   public String salt;
   public String passwordHash;
   public String lastIp;
   public long lastLogin;
   public long registeredAt;

   public AuthAccount() {
   }

   public AuthAccount(String username, String uuid, String salt, String passwordHash, String lastIp) {
      this.username = username.toLowerCase(Locale.ROOT);
      this.uuid = uuid;
      this.salt = salt;
      this.passwordHash = passwordHash;
      this.lastIp = lastIp;
      this.lastLogin = System.currentTimeMillis();
      this.registeredAt = System.currentTimeMillis();
   }
}
