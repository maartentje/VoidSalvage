package be.maarten.voidsalvage;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = VoidSalvage.MODID, value = Dist.CLIENT)
public final class ClientJunkFeedback {
    private static FloatingJunk target;
    private static boolean hookButtonHeld;
    private static final DustParticleOptions WHITE = new DustParticleOptions(0xffffff, 0.5F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(0x55ff55, 0.5F);
    private ClientJunkFeedback() {}

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        target = null;
        boolean pressed = Minecraft.getInstance().options.keyUse.isDown();
        if (!pressed && hookButtonHeld && player != null) ClientPacketDistributor.sendToServer(HookReleasePayload.INSTANCE);
        if (!pressed) hookButtonHeld = false;
        else if (player != null && player.getMainHandItem().getItem() instanceof SalvageHookItem) hookButtonHeld = true;
        if (player != null && player.tickCount % 2 == 0) drawConnections(player);
        if (player == null || !(player.getMainHandItem().getItem() instanceof SalvageHookItem hook)) return;
        var settings = HookSettingsPayload.clientView(hook.tier());
        if (settings != null) target = JunkTargeting.findTarget(player, settings.range());
    }

    private static void drawConnections(Player viewer) {
        for (FloatingJunk junk : JunkTargeting.nearby(viewer, 48)) {
            if (junk.retrieverId() == 0 || !(viewer.level().getEntity(junk.retrieverId()) instanceof Player owner)) continue;
            Vec3 look = owner.getViewVector(1.0F);
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
            if (owner.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) side = side.scale(-1);
            Vec3 start = owner.getEyePosition().add(look.scale(0.3)).add(side.scale(0.3)).add(0, -0.35, 0);
            Vec3 delta = JunkTargeting.center(junk).subtract(start);
            int count = Math.min(32, Math.max(2, (int) Math.ceil(delta.length() * 2)));
            var particle = junk.retrievalPhase() == 2 ? GREEN : WHITE;
            for (int i = 0; i <= count; i++) {
                Vec3 pos = start.add(delta.scale((double) i / count));
                viewer.level().addParticle(particle, pos.x, pos.y, pos.z, 0, 0, 0);
            }
        }
    }
    @SubscribeEvent public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        target = null;
        hookButtonHeld = false;
        HookSettingsPayload.clearClient();
        ReceiverRangeView.clear();
        JunkPoolPayload.clearClient();
        SalvagerRecipesPayload.clearClient();
        CrateRewardsPayload.clearClient();
        HookGlintPayload.clearClient();
    }

    public static int color(FloatingJunk junk) {
        Player player = Minecraft.getInstance().player;
        boolean inRange = false;
        if (player != null && player.getMainHandItem().getItem() instanceof SalvageHookItem hook) {
            var settings = HookSettingsPayload.clientView(hook.tier());
            inRange = settings != null && JunkTargeting.distance(player, junk) <= settings.range();
        }
        if (player != null && junk.retrieverId() == player.getId() && !junk.isRemoved()) return 0xff55ff55;
        if (inRange && junk.retrieverId() == 0 && junk == target && !junk.isRemoved()) return 0xff55ff55;
        if (junk.isWarning()) return 0xffff5555;
        if (inRange) return 0xffffff55;
        return 0xffffffff;
    }
}
