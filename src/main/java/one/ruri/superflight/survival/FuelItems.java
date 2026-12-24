package one.ruri.superflight.survival;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import one.ruri.superflight.engine.survival.SurvivalRules;

public final class FuelItems {
    private FuelItems() {}

    public static double endurance(ItemStack stack) {
        return stack.isEmpty() ? 0.0 : SurvivalRules.endurance(burnTicks(stack.getItem()));
    }

    private static double burnTicks(Item item) {
        if (item == Items.COAL_BLOCK) {
            return 16000.0;
        }

        if (item == Items.LAVA_BUCKET) {
            return 20000.0;
        }

        if (item == Items.DRIED_KELP_BLOCK) {
            return 4000.0;
        }

        if (item == Items.BLAZE_ROD) {
            return 2400.0;
        }

        if (item == Items.COAL || item == Items.CHARCOAL) {
            return 1600.0;
        }

        return item == Items.BLAZE_POWDER ? 1200.0 : 0.0;
    }
}
