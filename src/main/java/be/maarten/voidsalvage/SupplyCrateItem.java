package be.maarten.voidsalvage;

import com.mojang.logging.LogUtils;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.slf4j.Logger;

public class SupplyCrateItem extends Item {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final ResourceKey<LootTable> lootTable;
    public SupplyCrateItem(Properties properties, String name) {
        super(properties.stacksTo(64));
        lootTable = ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "crates/" + name));
    }
    public ResourceKey<LootTable> lootTable() { return lootTable; }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        var table = server.getServer().reloadableRegistries().lookup().lookup(Registries.LOOT_TABLE).flatMap(registry -> registry.get(lootTable));
        if (table.isEmpty() || table.get().value() == LootTable.EMPTY) {
            LOGGER.error("Cannot open supply crate: loot table {} is missing or failed to load", lootTable.identifier());
            player.sendOverlayMessage(Component.translatable("message.voidsalvage.crate.missing_loot"));
            return InteractionResult.FAIL;
        }
        final java.util.List<ItemStack> loot;
        try {
            var params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, player.position())
                    .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            loot = table.get().value().getRandomItems(params);
        } catch (RuntimeException exception) {
            LOGGER.error("Cannot generate supply crate loot from {}", lootTable.identifier(), exception);
            player.sendOverlayMessage(Component.translatable("message.voidsalvage.crate.missing_loot"));
            return InteractionResult.FAIL;
        }
        player.getItemInHand(hand).shrink(1);
        for (ItemStack stack : loot) if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
        if (player instanceof ServerPlayer serverPlayer) VoidSalvage.CRATE_OPENED.get().trigger(serverPlayer);
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 0.6F, 1.1F);
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.voidsalvage.crate.open").withStyle(ChatFormatting.GRAY));
    }
}
