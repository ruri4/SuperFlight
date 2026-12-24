package one.ruri.superflight.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.flight.BindInput;
import one.ruri.superflight.client.flight.BindStore;
import one.ruri.superflight.client.flight.ClientKeys;
import one.ruri.superflight.client.flight.MachBinds;
import one.ruri.superflight.mixin.KeyMappingAccessor;

public final class ControlPanelKey {
    public static final KeyMapping KEY =
            new KeyMapping("key.superflight.panel", Type.KEYBOARD, InputConstants.KEY_R, ClientKeys.CATEGORY);
    private static Key lastVanillaKey = Type.KEYBOARD.getOrCreate(InputConstants.KEY_R);
    private static int suppressPanelTicks;

    public static void suppressReopen() {
        KEY.consumeClick();
        suppressPanelTicks = 8;
    }

    public static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        syncFromVanilla();
        boolean vanillaPressed = KEY.consumeClick();
        if (minecraft.player != null && minecraft.gui.screen() == null) {
            if (suppressPanelTicks > 0) {
                suppressPanelTicks--;
            } else {
                if ((vanillaPressed || BindInput.pressed(0)) && CoreGate.allowPanel()) {
                    minecraft.gui.setScreen(new ControlPanelScreen());
                }
            }
        }
    }

    private static void syncFromVanilla() {
        Key current = ((KeyMappingAccessor) (Object) KEY).superflight$getKey();
        if (!current.equals(lastVanillaKey)) {
            lastVanillaKey = current;
            int token = BindStore.tokenOf(current);
            if (token != 0 && !MachBinds.isSingle(0, token)) {
                MachBinds.bindSingle(0, token);
            }
        }
    }

    public static void applyMachBind() {
        int[] keys = MachBinds.keys(0);
        if (keys.length == 0) {
            lastVanillaKey = ((KeyMappingAccessor) (Object) KEY).superflight$getKey();
        } else {
            Key wanted = BindStore.inputKey(keys[0]);
            lastVanillaKey = wanted;
            if (!wanted.equals(((KeyMappingAccessor) (Object) KEY).superflight$getKey())) {
                KEY.setKey(wanted);
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft != null && minecraft.options != null) {
                    minecraft.options.save();
                }
            }
        }
    }
}
