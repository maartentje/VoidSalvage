package be.maarten.voidsalvage;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Shared tint source for layer 1 of every supply crate model. */
public record CrateOverlayTint() implements ItemTintSource {
    public static final MapCodec<CrateOverlayTint> CODEC = MapCodec.unit(new CrateOverlayTint());
    private static final Map<String, Integer> COLORS = Map.of(
            "forest_crate", 0x648B42, "desert_crate", 0xD6B456, "jungle_crate", 0x25865D,
            "ocean_crate", 0x418DA9, "frozen_crate", 0xA0D6E6, "swamp_crate", 0x717A38,
            "farm_crate", 0xD18B41, "nether_crate", 0xA84439, "end_crate", 0xA480C4);

    @Override public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return 0xff000000 | (id.getNamespace().equals(VoidSalvage.MODID) ? COLORS.getOrDefault(id.getPath(), 0xffffff) : 0xffffff);
    }
    @Override public MapCodec<CrateOverlayTint> type() { return CODEC; }
}
