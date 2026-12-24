package one.ruri.superflight.item;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import org.slf4j.Logger;

public final class ModItems {
    private static final Logger LOG = ModLog.forClass(ModItems.class);
    private static final Identifier MACH_DRIVE_ID = Identifier.fromNamespaceAndPath(ModSounds.MOD_ID, "mach_drive");
    private static final Identifier MAIN_TAB_ID = Identifier.fromNamespaceAndPath(ModSounds.MOD_ID, "main");

    public static final Item MACH_DRIVE = Registry.register(
            BuiltInRegistries.ITEM,
            MACH_DRIVE_ID,
            new MachDriveItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, MACH_DRIVE_ID))));

    public static final CreativeModeTab MACH_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            MAIN_TAB_ID,
            FabricCreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.superflight"))
                    .icon(() -> new ItemStack(MACH_DRIVE))
                    .displayItems((params, output) -> output.accept(MACH_DRIVE))
                    .build());

    private ModItems() {}

    public static void init() {
        LOG.debug("Registered creative tab {}", BuiltInRegistries.CREATIVE_MODE_TAB.getKey(MACH_TAB));
    }
}
