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

@Mod(value = VoidSalvage.MODID, dist = Dist.CLIENT)
public class VoidSalvageClient {
    public VoidSalvageClient(ModContainer container, IEventBus bus) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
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
}
