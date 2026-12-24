package one.ruri.superflight.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.survival.MachCoreData;

public class MachDriveItem extends Item {
    private static final double ARMOR_POINTS = 10.0;
    private static final double ARMOR_TOUGHNESS = 5.0;
    private static final int ENCHANTMENT_VALUE = 12;
    private static final Identifier ARMOR_MODIFIER_ID =
            Identifier.fromNamespaceAndPath("superflight", "mach_drive_armor");
    private static final Identifier TOUGHNESS_MODIFIER_ID =
            Identifier.fromNamespaceAndPath("superflight", "mach_drive_toughness");

    public MachDriveItem(Properties properties) {
        super(properties
                .enchantable(12)
                .component(DataComponents.GLIDER, Unit.INSTANCE)
                .component(
                        DataComponents.EQUIPPABLE,
                        Equippable.builder(EquipmentSlot.CHEST)
                                .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                                .setDamageOnHurt(false)
                                .build())
                .component(
                        DataComponents.ATTRIBUTE_MODIFIERS,
                        ItemAttributeModifiers.builder()
                                .add(
                                        Attributes.ARMOR,
                                        new AttributeModifier(ARMOR_MODIFIER_ID, 10.0, Operation.ADD_VALUE),
                                        EquipmentSlotGroup.CHEST)
                                .add(
                                        Attributes.ARMOR_TOUGHNESS,
                                        new AttributeModifier(TOUGHNESS_MODIFIER_ID, 5.0, Operation.ADD_VALUE),
                                        EquipmentSlotGroup.CHEST)
                                .build()));
    }

    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_ELYTRA;
    }

    public int getEnchantmentValue() {
        return 12;
    }

    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    public static ItemStack wornStack(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof MachDriveItem ? chest : ItemStack.EMPTY;
    }

    public static boolean isWorn(Player player) {
        return !wornStack(player).isEmpty();
    }

    public static boolean dead(ItemStack stack, LivingEntity entity) {
        return !(entity instanceof Player player && (player.isCreative() || player.isSpectator()))
                ? MachCoreData.offline(stack)
                : false;
    }

    public static ItemStack accessoryStack(Player player) {
        return ItemStack.EMPTY;
    }

    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return !dead(stack, entity);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag) {
        tooltip.accept(
                Component.translatable("item.superflight.mach_drive.desc").withStyle(ChatFormatting.GRAY));
        if (PhysicsSettings.BLOCK_ELYTRA_ACCESSORIES.get()) {
            tooltip.accept(Component.translatable("item.superflight.mach_drive.accessory_warning")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }
}
