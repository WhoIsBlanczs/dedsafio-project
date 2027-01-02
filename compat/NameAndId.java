package ar.hombrosafio.compat;
import java.util.UUID; import com.mojang.authlib.GameProfile; import net.minecraft.core.UUIDUtil;
public record NameAndId(UUID id, String name) { public NameAndId(GameProfile g) { this(g.getId(), g.getName()); } public static NameAndId createOffline(String n) { return new NameAndId(UUIDUtil.createOfflinePlayerUUID(n), n); } public GameProfile perfil() { return new GameProfile(id, name); } }
