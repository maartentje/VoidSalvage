package be.maarten.voidsalvage;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class SalvageNetItem extends BlockItem {
    public SalvageNetItem(Block block, Properties properties) { super(block, properties); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        Integer clearance = HookSettingsPayload.clientNetClearance();
        if (clearance == null) tooltip.accept(Component.translatable("tooltip.voidsalvage.net.unsynced").withStyle(ChatFormatting.DARK_GRAY));
        else tooltip.accept(Component.translatable("tooltip.voidsalvage.net.clearance", clearance).withStyle(ChatFormatting.GRAY));
    }
}
