package be.maarten.voidsalvage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = VoidSalvage.MODID)
public final class StarterHook {
    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !VoidSalvageConfig.GIVE_STARTER_HOOK.get()
                || player.getData(VoidSalvage.STARTER_HOOK_GRANTED.get())) return;
        player.getInventory().placeItemBackInInventory(new ItemStack(VoidSalvage.CRUDE_HOOK.get()));
        player.setData(VoidSalvage.STARTER_HOOK_GRANTED.get(), true);
    }
    private StarterHook() {}
}
