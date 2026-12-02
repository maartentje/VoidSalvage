package be.maarten.voidsalvage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Display-only snapshot of the server's actual recipes and duration. */
public record SalvagerRecipesPayload(List<SalvagerRecipe> recipes, int duration) implements CustomPacketPayload {
    public static final Type<SalvagerRecipesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "salvager_recipes"));
    private record Sent(RecipeMap map, int duration) {}
    private static final Map<ServerPlayer, Sent> LAST = new WeakHashMap<>();
    private static volatile SalvagerRecipesPayload client;
    private static Runnable changed = () -> {};
    private static final StreamCodec<RegistryFriendlyByteBuf, SalvagerRecipesPayload> CODEC = StreamCodec.of(
            (buf, value) -> { buf.writeVarInt(value.duration); buf.writeVarInt(value.recipes.size()); for (var recipe : value.recipes) SalvagerRecipe.STREAM_CODEC.encode(buf, recipe); },
            buf -> { int duration = buf.readVarInt(), count = buf.readVarInt(); if (duration < 1 || count < 0 || count > 100000) throw new IllegalArgumentException("Invalid Salvager recipe snapshot");
                List<SalvagerRecipe> recipes = new ArrayList<>(); for (int i = 0; i < count; i++) recipes.add(SalvagerRecipe.STREAM_CODEC.decode(buf)); return new SalvagerRecipesPayload(List.copyOf(recipes), duration); });
    public static void register(RegisterPayloadHandlersEvent event) { event.registrar("2").playToClient(TYPE, CODEC, (payload, context) -> { client = payload; changed.run(); }); }
    @Override public Type<SalvagerRecipesPayload> type() { return TYPE; }
    public static SalvagerRecipesPayload clientSnapshot() { return client; }
    public static void onClientChanged(Runnable callback) { changed = callback; }
    public static void clearClient() { client = null; changed.run(); }
    public static void clearServer() { LAST.clear(); }
    public static void syncIfChanged(ServerPlayer player) {
        if (LAST.containsKey(player) && player.tickCount % 20 != 0) return;
        var map = player.level().getServer().getRecipeManager().recipeMap();
        int duration = VoidSalvageConfig.SALVAGER_DURATION.get();
        var sent = new Sent(map, duration);
        if (!sent.equals(LAST.get(player))) {
            var recipes = map.byType(VoidSalvage.SALVAGER_RECIPE_TYPE.get()).stream().map(holder -> holder.value()).toList();
            PacketDistributor.sendToPlayer(player, new SalvagerRecipesPayload(recipes, duration));
            LAST.put(player, sent);
        }
    }
}
