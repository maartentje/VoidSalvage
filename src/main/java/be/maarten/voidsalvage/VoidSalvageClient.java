package be.maarten.voidsalvage;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterDebugRenderersEvent;
import net.minecraft.resources.Identifier;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

@Mod(value = VoidSalvage.MODID, dist = Dist.CLIENT)
public class VoidSalvageClient {
    public VoidSalvageClient(ModContainer container, IEventBus bus) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(VoidSalvageClient::appendTooltips);
        bus.addListener(VoidSalvageClient::registerRenderers);
        bus.addListener(VoidSalvageClient::registerTints);
        bus.addListener(VoidSalvageClient::registerItemModels);
        bus.addListener(VoidSalvageClient::registerScreens);
        bus.addListener(VoidSalvageClient::registerDebugRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(VoidSalvage.FLOATING_JUNK.get(), FloatingJunkRenderer::new);
    }

    private static void registerTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "crate_overlay"), CrateOverlayTint.CODEC);
    }

    private static void registerItemModels(RegisterItemModelsEvent event) {
        event.register(Identifier.fromNamespaceAndPath(VoidSalvage.MODID, "hook_glint"), HookGlintModel.Unbaked.CODEC);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(VoidSalvage.SALVAGE_NET_MENU.get(), SalvageNetScreen::new);
        event.register(VoidSalvage.SALVAGER_MENU.get(), SalvagerScreen::new);
        event.register(VoidSalvage.SALVAGE_RECEIVER_MENU.get(), SalvageReceiverScreen::new);
    }
    private static void registerDebugRenderers(RegisterDebugRenderersEvent event) { event.register(ReceiverRangeView::new); }

    private static void appendTooltips(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var tooltip = event.getToolTip();
        if (stack.getItem() instanceof SalvageHookItem hook) {
            var window = Minecraft.getInstance().getWindow();
            boolean shift = GLFW.glfwGetKey(window.handle(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(window.handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (!shift) {
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.shift").withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            var values = HookSettingsPayload.clientView(hook.tier());
            if (values == null) {
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.unsynced").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.range", values.range()).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.duration", String.format(Locale.ROOT, "%.2f", values.duration() / 20.0)).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.interval", String.format(Locale.ROOT, "%.2f", values.interval() / 20.0)).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.voidsalvage.hook.limit", values.maxJunk()).withStyle(ChatFormatting.GRAY));
            }
        } else if (stack.is(VoidSalvage.SALVAGER_ITEM.get())) {
            tooltip.add(Component.translatable("tooltip.voidsalvage.salvager.description").withStyle(ChatFormatting.GRAY));
        } else if (stack.is(VoidSalvage.SALVAGE_RECEIVER_ITEM.get())) {
            tooltip.add(Component.translatable("tooltip.voidsalvage.receiver.description").withStyle(ChatFormatting.GRAY));
        }
    }
}
