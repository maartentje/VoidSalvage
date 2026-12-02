package be.maarten.voidsalvage;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.criterion.PlayerTrigger;

@Mod(VoidSalvage.MODID)
public class VoidSalvage {
    public static final String MODID = "voidsalvage";

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, MODID);
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> JUNK_RETRIEVED = TRIGGERS.register("junk_retrieved", PlayerTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> EPIC_JUNK_RETRIEVED = TRIGGERS.register("epic_junk_retrieved", PlayerTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> CRATE_OPENED = TRIGGERS.register("crate_opened", PlayerTrigger::new);

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> STARTER_HOOK_GRANTED = ATTACHMENTS.register("starter_hook_granted", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("granted")).copyOnDeath().build());
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<SalvagerRecipe>> SALVAGER_RECIPE_TYPE = RECIPE_TYPES.register("salvaging", () -> RecipeType.simple(Identifier.fromNamespaceAndPath(MODID, "salvaging")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SalvagerRecipe>> SALVAGER_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register("salvaging", () -> new RecipeSerializer<>(SalvagerRecipe.CODEC, SalvagerRecipe.STREAM_CODEC));
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<FloatingJunk>> FLOATING_JUNK = ENTITIES.registerEntityType("floating_junk", FloatingJunk::new, MobCategory.MISC, builder -> builder.sized(0.25F, 0.25F).noSave().noLootTable().clientTrackingRange(8).updateInterval(2));
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredBlock<SalvageNetBlock> SALVAGE_NET = BLOCKS.registerBlock("salvage_net", SalvageNetBlock::new, p -> p.strength(1.0F, 2.0F).noOcclusion());
    public static final DeferredItem<Item> NET = ITEMS.registerSimpleItem("net", p -> p.stacksTo(64));
    public static final DeferredItem<BlockItem> SALVAGE_NET_ITEM = ITEMS.registerItem("salvage_net", properties -> new SalvageNetItem(SALVAGE_NET.get(), properties), properties -> properties.useBlockDescriptionPrefix());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SalvageNetBlockEntity>> SALVAGE_NET_ENTITY = BLOCK_ENTITIES.register("salvage_net", () -> new BlockEntityType<>(SalvageNetBlockEntity::new, SALVAGE_NET.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<SalvageNetMenu>> SALVAGE_NET_MENU = MENUS.register("salvage_net", () -> new MenuType<>(SalvageNetMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredBlock<SalvagerBlock> SALVAGER = BLOCKS.registerBlock("salvager", SalvagerBlock::new, p -> p.strength(2.0F).noOcclusion());
    public static final DeferredItem<BlockItem> SALVAGER_ITEM = ITEMS.registerSimpleBlockItem("salvager", SALVAGER);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SalvagerBlockEntity>> SALVAGER_ENTITY = BLOCK_ENTITIES.register("salvager", () -> new BlockEntityType<>(SalvagerBlockEntity::new, SALVAGER.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<SalvagerMenu>> SALVAGER_MENU = MENUS.register("salvager", () -> new MenuType<>(SalvagerMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredBlock<SalvageReceiverBlock> SALVAGE_RECEIVER = BLOCKS.registerBlock("salvage_receiver", SalvageReceiverBlock::new, p -> p.strength(3.0F, 6.0F).noOcclusion());
    public static final DeferredItem<BlockItem> SALVAGE_RECEIVER_ITEM = ITEMS.registerSimpleBlockItem("salvage_receiver", SALVAGE_RECEIVER);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SalvageReceiverBlockEntity>> SALVAGE_RECEIVER_ENTITY = BLOCK_ENTITIES.register("salvage_receiver", () -> new BlockEntityType<>(SalvageReceiverBlockEntity::new, SALVAGE_RECEIVER.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<SalvageReceiverMenu>> SALVAGE_RECEIVER_MENU = MENUS.register("salvage_receiver", () -> new MenuType<>(SalvageReceiverMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<SalvageHookItem> CRUDE_HOOK = ITEMS.registerItem("crude_hook", p -> new SalvageHookItem(p, SalvageHookItem.Tier.CRUDE));
    public static final DeferredItem<SalvageHookItem> REINFORCED_HOOK = ITEMS.registerItem("reinforced_hook", p -> new SalvageHookItem(p, SalvageHookItem.Tier.REINFORCED));
    public static final DeferredItem<SalvageHookItem> SUPERIOR_HOOK = ITEMS.registerItem("superior_hook", p -> new SalvageHookItem(p, SalvageHookItem.Tier.SUPERIOR));
    public static final List<DeferredItem<Item>> INDUSTRIAL_SCRAP = registerItems("copper_gear", "rusted_plate", "broken_machine_frame", "tarnished_circuit", "tangled_wiring", "heavy_metal_scrap", "alloy_scrap");
    public static final List<DeferredItem<Item>> NATURAL_DEBRIS = registerItems("driftwood", "soil_clump", "rotten_clump", "crumbling_stone", "mineral_deposit", "crystal_fragment", "gemstone_cluster");
    public static final List<DeferredItem<SupplyCrateItem>> SUPPLY_CRATES = Arrays.stream(new String[]{"forest", "desert", "jungle", "ocean", "frozen", "swamp", "farm", "nether", "end"})
            .map(name -> ITEMS.registerItem(name + "_crate", properties -> new SupplyCrateItem(properties.rarity(defaultRarity(name + "_crate")), name))).toList();
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VOID_SALVAGE_TAB = CREATIVE_MODE_TABS.register("void_salvage", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.voidsalvage"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> CRUDE_HOOK.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(CRUDE_HOOK.get());
                output.accept(REINFORCED_HOOK.get());
                output.accept(SUPERIOR_HOOK.get());
                output.accept(NET.get());
                output.accept(SALVAGE_NET_ITEM.get());
                output.accept(SALVAGER_ITEM.get());
                output.accept(SALVAGE_RECEIVER_ITEM.get());
                INDUSTRIAL_SCRAP.forEach(item -> output.accept(item.get()));
                NATURAL_DEBRIS.forEach(item -> output.accept(item.get()));
                SUPPLY_CRATES.forEach(item -> output.accept(item.get()));
            })
            .build());

    private static List<DeferredItem<Item>> registerItems(String... names) {
        return Arrays.stream(names).map(name -> ITEMS.registerSimpleItem(name, properties -> properties.stacksTo(64).rarity(defaultRarity(name)))).toList();
    }

    // Display defaults only. Datapack junk rarity always controls gameplay selection.
    private static Rarity defaultRarity(String name) {
        return switch (name) {
            case "tangled_wiring", "broken_machine_frame", "alloy_scrap", "jungle_crate", "frozen_crate", "swamp_crate" -> Rarity.UNCOMMON;
            case "mineral_deposit", "crystal_fragment", "heavy_metal_scrap", "tarnished_circuit", "ocean_crate", "nether_crate" -> Rarity.RARE;
            case "gemstone_cluster", "end_crate" -> Rarity.EPIC;
            default -> Rarity.COMMON;
        };
    }

    public VoidSalvage(IEventBus modEventBus, ModContainer container) {
        TRIGGERS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        SalvagerAutomationChecks.FUNCTIONS.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        container.registerConfig(ModConfig.Type.COMMON, VoidSalvageConfig.SPEC);
        modEventBus.addListener(HookDebugPayload::register);
        modEventBus.addListener(HookSettingsPayload::register);
        modEventBus.addListener(JunkPoolPayload::register);
        modEventBus.addListener(SalvagerRecipesPayload::register);
        modEventBus.addListener(CrateRewardsPayload::register);
        modEventBus.addListener(HookReleasePayload::register);
        modEventBus.addListener(HookGlintPayload::register);
        modEventBus.addListener(VoidSalvage::registerCapabilities);
        modEventBus.addListener(SalvagerAutomationChecks::register);
        modEventBus.addListener(SupplyCrateChecks::register);
        modEventBus.addListener(HookRecipeChecks::register);
        modEventBus.addListener(SalvageReceiverChecks::register);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, SALVAGE_NET_ENTITY.get(), WorldlyContainerWrapper::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK, SALVAGER_ENTITY.get(), (entity, side) -> entity.automation());
        event.registerBlockEntity(Capabilities.Item.BLOCK, SALVAGE_RECEIVER_ENTITY.get(), WorldlyContainerWrapper::new);
    }
}
