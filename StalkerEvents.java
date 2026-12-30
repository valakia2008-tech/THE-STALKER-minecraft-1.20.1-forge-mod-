package nl.horror.stalker;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = StalkerMod.ID)
public class StalkerEvents {
    private static final Map<UUID, Integer> NEXT_SPAWN = new HashMap<>();
    private static final Map<UUID, Integer> COUNTDOWN = new HashMap<>();

    public static void startCountdown(ServerPlayer p) {
        COUNTDOWN.put(p.getUUID(), 20 * 60); // 1 minuut
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.isSpectator() || !p.isAlive()) {
            COUNTDOWN.remove(p.getUUID());
            return;
        }
        UUID id = p.getUUID();

        if (COUNTDOWN.containsKey(id)) {
            int left = COUNTDOWN.merge(id, -1, Integer::sum);
            if (left <= 0 && spawn(p, true, 14, 22)) {
                COUNTDOWN.remove(id);
                p.playNotifySound(SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1F, 0.7F);
            }
            return;
        }

        int wait = NEXT_SPAWN.getOrDefault(id, 20 * 60);
        if (wait > 0) {
            NEXT_SPAWN.put(id, wait - 1);
            return;
        }
        boolean exists = !p.serverLevel().getEntities(StalkerMod.STALKER.get(),
                s -> id.equals(s.getTargetPlayer())).isEmpty();
        if (!exists && spawn(p, false, 18, 30)) {
            NEXT_SPAWN.put(id, 20 * (120 + p.getRandom().nextInt(180)));
        } else {
            NEXT_SPAWN.put(id, 100);
        }
    }

    private static boolean spawn(ServerPlayer p, boolean chase, int min, int max) {
        StalkerEntity s = StalkerMod.STALKER.get().create(p.serverLevel());
        if (s == null || !moveNear(s, p, min, max)) return false;
        s.setTargetPlayer(p.getUUID(), chase);
        return p.serverLevel().addFreshEntity(s);
    }

    public static boolean moveNear(StalkerEntity s, ServerPlayer p, int min, int max) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 40; i++) {
            double angle = p.getRandom().nextDouble() * Math.PI * 2;
            double dist = min + p.getRandom().nextInt(max - min + 1);
            int x = (int) Math.floor(p.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(p.getZ() + Math.sin(angle) * dist);
            for (int y = p.getBlockY() + 8; y >= p.getBlockY() - 8; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!level.isLoaded(pos)) break;
                if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP))
                    continue;
                s.moveTo(x + 0.5, y, z + 0.5, 0, 0);
                if (level.noCollision(s) && !level.containsAnyLiquid(s.getBoundingBox())) return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent e) {
        NEXT_SPAWN.clear();
        COUNTDOWN.clear();
    }

    // Testcommando's: /stalker kijk  en  /stalker jaag
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("stalker")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("kijk").executes(c ->
                        spawn(c.getSource().getPlayerOrException(), false, 12, 18) ? 1 : 0))
                .then(Commands.literal("jaag").executes(c ->
                        spawn(c.getSource().getPlayerOrException(), true, 14, 20) ? 1 : 0)));
    }
}
