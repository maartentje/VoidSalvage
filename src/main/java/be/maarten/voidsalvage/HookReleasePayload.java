package be.maarten.voidsalvage;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Signals physical release even if changing slots already interrupted vanilla item use. */
public record HookReleasePayload() implements CustomPacketPayload {
    public static final HookReleasePayload INSTANCE = new HookReleasePayload();
    public static final Type<HookReleasePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_release"));
    @Override public Type<HookReleasePayload> type() { return TYPE; }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, StreamCodec.unit(INSTANCE), (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) HookRetrieval.release(player);
        });
    }
}
