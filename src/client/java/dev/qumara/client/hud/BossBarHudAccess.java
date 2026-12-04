package dev.qumara.client.hud;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.LerpingBossEvent;

public interface BossBarHudAccess {
   Map<UUID, LerpingBossEvent> qumara$bars();
}
