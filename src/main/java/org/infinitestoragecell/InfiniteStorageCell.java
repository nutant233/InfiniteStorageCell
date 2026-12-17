package org.infinitestoragecell;

import net.minecraft.world.item.CreativeModeTab;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.stacks.AEKeyType;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellGuiHandler;
import appeng.api.storage.cells.ICellHandler;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.infinitestoragecell.storage.InfinityCellHandler;
import org.infinitestoragecell.storage.InfinityCellSavaedData;

@Mod(InfiniteStorageCell.MODID)
public class InfiniteStorageCell {

    public static final String MODID = "infinitestoragecell";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> INFINITE_CELL_COMPONENT = ITEMS.register("infinite_cell_component", () -> new Item(new Item.Properties().tab(CreativeModeTab.TAB_MISC).fireResistant()));
    public static final RegistryObject<Item> INFINITY_ITEM_CELL = ITEMS.register("infinity_item_cell", () -> new InfinityCellItem(AEKeyType.items()));
    public static final RegistryObject<Item> INFINITY_FLUID_CELL = ITEMS.register("infinity_fluid_cell", () -> new InfinityCellItem(AEKeyType.fluids()));
    public static final RegistryObject<Item> INFINITY_GENERAL_CELL = ITEMS.register("infinity_general_cell", () -> new InfinityCellItem(null));

    public static final RegistryObject<Item> INFINITY_BIG_CELL = ITEMS.register("infinity_big_cell", () -> new InfinityCellItem(null));

    public InfiniteStorageCell() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
        ITEMS.register(modEventBus);
        modEventBus.register(Config.class);
        MinecraftForge.EVENT_BUS.addListener(InfiniteStorageCell::onLevelLoad);
        MinecraftForge.EVENT_BUS.addListener(InfiniteStorageCell::onLevelUnload);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            StorageCells.addCellHandler(InfinityCellHandler.INSTANCE);
            StorageCells.addCellGuiHandler(new InfinityCellGuiHandler());
        });
    }

    private static void onLevelLoad(WorldEvent.Load event) {
        if (event.getWorld() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            InfinityCellSavaedData.INSTANCE = level.getDataStorage().computeIfAbsent(
                    InfinityCellSavaedData::new, InfinityCellSavaedData::new, "infinite_storage_cell_data");
        }
    }

    private static void onLevelUnload(WorldEvent.Unload event) {
        if (event.getWorld() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            InfinityCellSavaedData.INSTANCE = null;
        }
    }
    private static class InfinityCellGuiHandler implements ICellGuiHandler {

        @Override
        public boolean isSpecializedFor(ItemStack cell) {
            return cell.getItem() instanceof InfinityCellItem;
        }

        @Override
        public void openChestGui(Player player, IChestOrDrive chest, ICellHandler cellHandler, ItemStack cell) {
            MenuOpener.open(MEStorageMenu.TYPE, player, MenuLocators.forBlockEntity(((BlockEntity) chest)));
        }
    }
}
