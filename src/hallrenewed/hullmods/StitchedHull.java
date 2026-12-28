package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.impl.campaign.DModManager;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

/** Patchwork: D-mods are good for something. */
public final class StitchedHull extends HallHullMod {

    private static final float EACH = 3f;

    public StitchedHull() {
        super("3%", "3%");
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        if (stats.getVariant() == null) return;
        float percent = EACH * DModManager.getNumDMods(stats.getVariant());
        if (percent <= 0f) return;
        stats.getFluxDissipation().modifyPercent(id, percent);
        stats.getArmorBonus().modifyPercent(id, percent);
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize, ShipAPI ship, float width, boolean isForModSpec) {
        if (ship == null || isForModSpec) return;
        int count = DModManager.getNumDMods(ship.getVariant());
        tooltip.addPara("D-mods on this ship: %s", 10f, Misc.getHighlightColor(), "" + count);
    }
}
