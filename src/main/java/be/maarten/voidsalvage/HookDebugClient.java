package be.maarten.voidsalvage;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = VoidSalvage.MODID, value = Dist.CLIENT)
public final class HookDebugClient {
    private static long lastRequestNanos;
    private static boolean hasSentRequest;

    private HookDebugClient() {}

    @SubscribeEvent
    public static void onEmptyLeftClick(PlayerInteractEvent.LeftClickEmpty event) {
        if (event.getEntity().isCreative() && event.getEntity().getMainHandItem().getItem() instanceof SalvageHookItem) {
            long now = System.nanoTime();
            if (hasSentRequest && now - lastRequestNanos < 1_000_000_000L) return;
            lastRequestNanos = now;
            hasSentRequest = true;
            ClientPacketDistributor.sendToServer(HookDebugPayload.INSTANCE);
        }
    }
}
