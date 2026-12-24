package one.ruri.superflight.survival;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.engine.survival.SurvivalTick;
import one.ruri.superflight.item.MachDriveItem;

public final class MachCoreData {
    private static final String FUEL = "MachFuel";
    private static final String HEAT = "MachHeat";
    private static final String OFFLINE = "MachOffline";
    private static final String BURST_FUEL = "MachBurstFuel";
    private static final String BURST_HEAT = "MachBurstHeat";
    public static final double UNSET = -1.0;

    private MachCoreData() {}

    public static ItemStack wornCore(Player player) {
        return MachDriveItem.wornStack(player);
    }

    public static boolean hasCore(Player player) {
        return !wornCore(player).isEmpty();
    }

    private static CompoundTag copyTag(ItemStack core) {
        return ((CustomData) core.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
    }

    private static void storeTag(ItemStack core, CompoundTag tag) {
        core.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static double fuel(ItemStack core) {
        CompoundTag tag = copyTag(core);
        return tag.contains("MachFuel") ? tag.getDoubleOr("MachFuel", 0.0) : -1.0;
    }

    public static double heat(ItemStack core) {
        CompoundTag tag = copyTag(core);
        return tag.contains("MachHeat") ? tag.getDoubleOr("MachHeat", 0.0) : -1.0;
    }

    public static void setFuel(ItemStack core, double endurance) {
        CompoundTag tag = copyTag(core);
        tag.putDouble("MachFuel", Math.max(0.0, endurance));
        storeTag(core, tag);
    }

    public static void setHeat(ItemStack core, double heat) {
        CompoundTag tag = copyTag(core);
        tag.putDouble("MachHeat", Math.max(0.0, heat));
        storeTag(core, tag);
    }

    public static boolean offline(ItemStack core) {
        return copyTag(core).getBooleanOr("MachOffline", false);
    }

    public static void setOffline(ItemStack core, boolean offline) {
        CompoundTag tag = copyTag(core);
        tag.putBoolean("MachOffline", offline);
        storeTag(core, tag);
    }

    public static double burstFuel(ItemStack core) {
        CompoundTag tag = copyTag(core);
        return tag.contains("MachBurstFuel") ? tag.getDoubleOr("MachBurstFuel", 0.0) : 0.0;
    }

    public static double burstHeat(ItemStack core) {
        CompoundTag tag = copyTag(core);
        return tag.contains("MachBurstHeat") ? tag.getDoubleOr("MachBurstHeat", 0.0) : 0.0;
    }

    public static SurvivalTick.Core read(ItemStack core) {
        return new SurvivalTick.Core(fuel(core), heat(core), offline(core), burstFuel(core), burstHeat(core));
    }

    public static void write(ItemStack core, SurvivalTick.Core before, SurvivalTick.Core after) {
        if (after.burstFuel() != before.burstFuel() || after.burstHeat() != before.burstHeat()) {
            setBurst(core, after.burstFuel(), after.burstHeat());
        }

        setFuel(core, after.fuel());
        setHeat(core, after.heat());
        setOffline(core, after.offline());
    }

    public static void setBurst(ItemStack core, double fuel, double heat) {
        CompoundTag tag = copyTag(core);
        tag.putDouble("MachBurstFuel", Math.max(0.0, fuel));
        tag.putDouble("MachBurstHeat", Math.max(0.0, heat));
        storeTag(core, tag);
    }

    public static void initialise(ItemStack core, Player player) {
        if (fuel(core) == -1.0) {
            setFuel(core, SurvivalRules.tankMax(MachPlayerData.track(player, 2)));
        }

        if (heat(core) == -1.0) {
            setHeat(core, 0.0);
        }
    }

    public static void clearConsumables(ItemStack core) {
        setFuel(core, 0.0);
        setHeat(core, 0.0);
        setBurst(core, 0.0, 0.0);
    }
}
