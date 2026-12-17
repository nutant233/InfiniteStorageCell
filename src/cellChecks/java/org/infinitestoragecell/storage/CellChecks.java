package org.infinitestoragecell.storage;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import static org.infinitestoragecell.InfiniteStorageCell.*;

@EventBusSubscriber(modid = MODID)
public class CellChecks {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SubscribeEvent
    public static void verify(ServerStartedEvent event) {
        var server = event.getServer();
        var manager = server.getRecipeManager();
        for (String id : new String[]{"infinite_cell_component", "infinity_item_cell", "infinity_fluid_cell", "infinity_general_cell"}) {
            manager.byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(MODID, id))).orElseThrow();
        }
        var recipe = (SmithingTransformRecipe) manager.byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.fromNamespaceAndPath(MODID, "infinity_big_cell"))).orElseThrow().value();
        var base = new ItemStack(INFINITY_GENERAL_CELL.get());
        var normal = StorageCells.getCellInventory(base, null);
        var key = AEItemKey.of(Items.DIAMOND);
        var water = AEFluidKey.of(Fluids.WATER);
        var source = IActionSource.empty();
        var act = Actionable.MODULATE;
        var sim = Actionable.SIMULATE;
        long max = Long.MAX_VALUE;
        check(normal.insert(key, max, sim, source) == max && !base.has(UUID), "simulation changed empty cell");
        check(normal.insert(key, max, act, source) == max && normal.insert(key, 1, act, source) == 0, "ordinary cap");
        check(normal.insert(water, 1000, act, source) == 1000, "initial fluid");
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var codec = InfinityCellSavedData.TYPE.codec();
        var initial = codec.encodeStart(ops, InfinityCellSavedData.INSTANCE).getOrThrow();
        InfinityCellSavedData.INSTANCE = codec.parse(ops, initial).getOrThrow();
        var template = BuiltInRegistries.ITEM.getValue(Identifier.parse("ae2:fluix_upgrade_smithing_template"));
        var input = new SmithingRecipeInput(new ItemStack(template), base, new ItemStack(INFINITE_CELL_COMPONENT.get()));
        check(recipe.matches(input, server.overworld()), "upgrade inputs");
        var result = recipe.assemble(input);
        check(result.is(INFINITY_BIG_CELL.get()) && base.get(UUID).equals(result.get(UUID)), "upgrade lost UUID");
        var big = StorageCells.getCellInventory(result, null);
        check(big.extract(key, max, sim, source) == max && big.extract(water, max, sim, source) == 1000, "upgrade lost contents");
        check(big.insert(key, max, sim, source) == max, "simulated overflow");
        var id = result.get(UUID);
        check(InfinityCellSavedData.INSTANCE.getCell(id) instanceof LongCellStorage, "simulation upgraded table");
        check(big.insert(key, max, act, source) == max, "upgrade insert");
        var upgraded = InfinityCellSavedData.INSTANCE.getCell(id);
        check(upgraded instanceof BigCellStorage, "expected BigInteger table");
        var reopened = StorageCells.getCellInventory(result, null);
        for (int i = 0; i < 2; i++) check(reopened.insert(key, max, act, source) == max, "large insert");
        check(InfinityCellSavedData.INSTANCE.getCell(id) == upgraded, "converted more than once");
        check(big.insert(key, 17, act, source) == 17, "small insert");
        check(big.insert(water, max, act, source) == max, "fluid overflow");
        var counter = new KeyCounter();
        counter.add(key, 9);
        big.getAvailableStacks(counter);
        check(counter.get(key) == max && counter.get(water) == max, "AE2 saturation");
        var saved = codec.encodeStart(ops, InfinityCellSavedData.INSTANCE).getOrThrow();
        InfinityCellSavedData.INSTANCE = codec.parse(ops, saved).getOrThrow();
        var loaded = StorageCells.getCellInventory(result, null);
        for (int i = 0; i < 4; i++) check(loaded.extract(key, max, act, source) == max, "large batch extraction");
        check(InfinityCellSavedData.INSTANCE.getCell(id) instanceof BigCellStorage, "lost BigInteger table");
        check(loaded.extract(key, max, act, source) == 17, "exact item remainder");
        check(loaded.extract(water, max, act, source) == max && loaded.extract(water, max, act, source) == 1000, "exact fluid remainder");
        check(!result.has(UUID) && !result.has(BYTE), "empty metadata");
        var fresh = new ItemStack(INFINITY_BIG_CELL.get());
        var freshCell = StorageCells.getCellInventory(fresh, null);
        check(freshCell.insert(key, 1, act, source) == 1 && InfinityCellSavedData.INSTANCE.getCell(fresh.get(UUID)) instanceof BigCellStorage, "first item not BigInteger");
        check(freshCell.extract(key, 1, act, source) == 1, "single item extraction");
        System.out.println("ISC_BIG_OK: single tables, one upgrade, smithing UUID, normal cap, exact items and fluids, AE saturation, NBT round trip");
    }
}
