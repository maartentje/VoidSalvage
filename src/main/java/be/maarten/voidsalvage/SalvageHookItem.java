package be.maarten.voidsalvage;

import net.minecraft.world.item.Item;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class SalvageHookItem extends Item {
    public enum Tier { CRUDE, REINFORCED, SUPERIOR }
    private final Tier tier;

    public SalvageHookItem(Properties properties, Tier tier) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public Tier tier() { return tier; }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 720000; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) HookRetrieval.begin(serverPlayer, player.getMainHandItem(), this);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (entity instanceof ServerPlayer player) HookRetrieval.release(player);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.description").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.retrieve").withStyle(ChatFormatting.GRAY));
        var values = HookSettingsPayload.clientView(tier);
        if (values == null) {
            tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.unsynced").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.range", values.range()).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.duration", String.format(Locale.ROOT, "%.2f", values.duration() / 20.0)).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.interval", String.format(Locale.ROOT, "%.2f", values.interval() / 20.0)).withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.voidsalvage.hook.limit", values.maxJunk()).withStyle(ChatFormatting.GRAY));
        }
    }
}
