package one.ruri.superflight.client.ui.panel;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.MachCosts;
import one.ruri.superflight.survival.operator.OperatorControls;

/** Upgrade tier ladder, warp toggle, and requirements column for page one. */
final class UpgradeColumn {
    private final List<PanelHit> hits;
    private final PanelButtons buttons;

    UpgradeColumn(List<PanelHit> hits, PanelButtons buttons) {
        this.hits = hits;
        this.buttons = buttons;
    }

    void upgradeColumn() {
        int mk = SurvivalClientState.displayMk();
        boolean warpOn = BorderDash.enabled();
        int activeLevel = mk >= 6 && !warpOn ? 5 : mk;
        float x = 14.0F;
        float width = 202.0F;
        float y = 57.0F;
        PanelParts.sectionHeader(x, y, width, "UPGRADE", PanelText.mk(mk));
        y += 16.0F;
        PanelDraw.text("CORE LEVEL", x, y + 5.1F, 6.2F, PanelPalette.MUTED, 0.14F);
        PanelDraw.textRight(PanelText.mk(mk) + " / MK-VI", x + width, y + 6.6F, 8.0F, PanelPalette.BLUE, 0.06F);
        PanelShapes.bar(
                x,
                y + 10.0F,
                width,
                3.0F,
                mk / 6.0F,
                PanelPalette.BAR_TRACK,
                PanelPalette.BLUE_BRIGHT,
                PanelPalette.BLUE);
        y += 20.0F;
        float ladderTop = y;
        PanelShapes.vline(x + 3.5F, ladderTop + 10.0F, 154.0F, PanelPalette.LINE_BLUE);

        for (int i = 0; i < 6; i++) {
            float rowTop = ladderTop + i * 29.0F;
            boolean active = i == activeLevel - 1;
            boolean unlocked = i < mk - 1 || i == mk - 1 && !active;
            boolean locked = !unlocked && !active;
            if (active) {
                PanelDraw.fill(x, rowTop, width, 29.0F, PanelPalette.PALE);
            }

            float bulletX = x + 0.5F;
            float bulletY = rowTop + 14.5F - 3.5F;
            if (active) {
                PanelDraw.fill(bulletX - 3.0F, bulletY - 3.0F, 13.0F, 13.0F, 776903640);
            }

            PanelDraw.fill(
                    bulletX,
                    bulletY,
                    7.0F,
                    7.0F,
                    !unlocked && !active ? PanelPalette.tone().empty() : PanelPalette.BLUE);
            PanelShapes.stroke(
                    bulletX, bulletY, 7.0F, 7.0F, !unlocked && !active ? PanelPalette.BLUE_BRIGHT : PanelPalette.BLUE);
            float textX = x + 13.0F;
            int nameColor = active ? PanelPalette.BLUE : PanelPalette.INK;
            int speedColor = PanelPalette.MUTED;
            int stateColor = active ? PanelPalette.BLUE : (unlocked ? PanelPalette.BLUE_BRIGHT : PanelPalette.FAINT);
            if (locked) {
                nameColor = PanelParts.fade(nameColor, 0.52F);
                speedColor = PanelParts.fade(speedColor, 0.52F);
                stateColor = PanelParts.fade(stateColor, 0.52F);
            }

            PanelDraw.text(
                    PanelText.mk(i + 1) + " · " + PanelText.stage(i), textX, rowTop + 13.0F, 8.0F, nameColor, 0.12F);
            PanelDraw.text(PanelText.speed(i), textX, rowTop + 21.0F, 6.0F, speedColor, 0.04F);
            String state = active ? "ACTIVE" : (unlocked ? "UNLOCKED" : "LOCKED");
            float stateRight = x + width - 4.0F;
            if (i == 5) {
                stateRight -= this.warpToggle(stateRight, rowTop, mk >= 6) + 6.0F;
            }

            PanelDraw.textRight(state, stateRight, rowTop + 15.0F, 5.4F, stateColor, 0.14F);
        }

        y = ladderTop + 174.0F;
        float nextTop = y + 7.0F;
        if (mk >= 6) {
            PanelDraw.text("HIGHEST TIER REACHED", x, nextTop + 5.0F, 6.2F, PanelPalette.MUTED, 0.1F);
            PanelDraw.textRight(PanelText.mk(mk), x + width, nextTop + 5.0F, 6.2F, PanelPalette.BLUE, 0.12F);
            if (!warpOn) {
                PanelDraw.text("WARP OFF DEFAULT - SWITCH ABOVE", x, nextTop + 16.0F, 4.8F, PanelPalette.MUTED, 0.04F);
                y = nextTop + 22.0F;
            } else {
                y = nextTop + 11.0F;
            }
        } else {
            PanelDraw.text("NEXT UNLOCK", x, nextTop + 5.0F, 6.2F, PanelPalette.MUTED, 0.1F);
            PanelDraw.textRight(
                    PanelText.mk(mk + 1) + " · " + PanelText.stage(mk),
                    x + width,
                    nextTop + 5.0F,
                    6.2F,
                    PanelPalette.BLUE,
                    0.12F);
            y = nextTop + 11.0F;
            y += UpgradeColumn.requirements(x, y, width, mk) + 6.0F;
        }

        if (PanelParts.operatorMode()) {
            int ownedMk = SurvivalClientState.mk();
            float half = (width - 6.0F) * 0.5F;
            this.buttons.primaryButton(
                    x,
                    y,
                    half,
                    22.0F,
                    ownedMk >= 6 ? "HIGHEST TIER" : "FREE " + PanelText.mk(ownedMk + 1),
                    6.2F,
                    OperatorControls.FREE_MK,
                    ownedMk < 6);
            this.buttons.primaryButton(
                    x + half + 6.0F, y, half, 22.0F, "MAX EVERYTHING", 6.2F, OperatorControls.MAX_ALL, true);
            return;
        }

        boolean canUpgrade = SurvivalClientState.survivalActive() && !SurvivalClientState.creative() && mk < 6;
        String label = mk >= 6 ? "HIGHEST TIER" : "UPGRADE CORE → " + PanelText.mk(mk + 1);
        this.buttons.primaryButton(x, y, width, 22.0F, label, 6.8F, 0, canUpgrade);
    }

    private float warpToggle(float rightX, float rowTop, boolean unlocked) {
        float boxSize = 12.0F;
        float boxX = rightX - boxSize;
        float boxY = rowTop + 14.5F - boxSize * 0.5F;
        float labelSize = 5.4F;
        float labelWidth = PanelDraw.textWidth("WARP", labelSize, 0.12F);
        PanelDraw.textRight(
                "WARP", boxX - 5.0F, boxY + 9.0F, labelSize, unlocked ? PanelPalette.BLUE : PanelPalette.FAINT, 0.12F);
        boolean on = ChunkSkipSettings.BORDER_DASH.get();
        PanelShapes.box(
                boxX,
                boxY,
                boxSize,
                boxSize,
                2.0F,
                unlocked && on ? PanelPalette.BLUE : PanelPalette.tone().empty(),
                unlocked ? PanelPalette.LINE_BLUE : PanelPalette.LINE,
                1.0F);
        if (unlocked && on) {
            PanelDraw.fill(
                    boxX + 3.0F,
                    boxY + 3.0F,
                    boxSize - 6.0F,
                    boxSize - 6.0F,
                    PanelPalette.tone().onAccent());
        }

        if (unlocked) {
            this.hits.add(new PanelHit(
                    boxX - labelWidth - 10.0F, boxY - 3.0F, labelWidth + boxSize + 16.0F, boxSize + 6.0F, () -> {
                        PanelSounds.switchValue();
                        ConfigStore.set(ChunkSkipSettings.BORDER_DASH, !ChunkSkipSettings.BORDER_DASH.get());
                        ConfigStore.save();
                    }));
        }

        return labelWidth + boxSize + 6.0F;
    }

    private static float requirements(float x, float top, float width, int mk) {
        List<PanelParts.Seg> segments = new ArrayList<>();
        if (mk == 1) {
            int elytra = elytraCount();
            segments.add(new PanelParts.Seg("ELYTRA ", PanelPalette.MUTED));
            segments.add(new PanelParts.Seg(elytra + " / 1  ", elytra >= 1 ? PanelPalette.BLUE : PanelPalette.BAD));
        }

        int[] branchTracks = SurvivalRules.MK_BRANCH_TRACKS[mk];
        int[] branchLevels = SurvivalRules.MK_BRANCH_LEVELS[mk];
        segments.add(new PanelParts.Seg("BRANCH ", PanelPalette.MUTED));
        if (branchTracks.length == 0) {
            segments.add(new PanelParts.Seg("NONE ", PanelPalette.INK2));
        } else {
            for (int i = 0; i < branchTracks.length; i++) {
                int level = PanelParts.trackLevel(branchTracks[i]);
                boolean ok = level >= branchLevels[i];
                String name = PanelParts.trackName(branchTracks[i]);
                segments.add(new PanelParts.Seg(
                        name + " " + level + "/" + branchLevels[i] + "  ", ok ? PanelPalette.INK2 : PanelPalette.BAD));
            }
        }

        int level = Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.experienceLevel;
        int requiredXp = SurvivalRules.MK_XP[Math.min(mk, 5)];
        segments.add(new PanelParts.Seg("XP ", PanelPalette.MUTED));
        segments.add(new PanelParts.Seg(
                level + " / " + requiredXp + "  ", level >= requiredXp ? PanelPalette.INK2 : PanelPalette.BAD));

        for (MachCosts.ItemCost cost : MachCosts.mkBill(mk)) {
            ItemStack stack = new ItemStack(cost.item());
            String name = stack.getHoverName().getString();
            int have = PanelParts.count(cost.item());
            segments.add(new PanelParts.Seg(
                    name + " ×" + cost.count() + "  ", have >= cost.count() ? PanelPalette.INK2 : PanelPalette.BAD));
        }

        if (PanelParts.operatorMode()) {
            PanelParts.paragraph(x, top, width, 5.7F, 0.03F, PanelParts.noCost());
            return PanelParts.measureParagraph(width, 5.7F, 0.03F, segments);
        }

        return PanelParts.paragraph(x, top, width, 5.7F, 0.03F, segments);
    }

    private static int elytraCount() {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }

        int total = PanelParts.count(Items.ELYTRA);
        if (Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            total++;
        }

        return total;
    }
}
