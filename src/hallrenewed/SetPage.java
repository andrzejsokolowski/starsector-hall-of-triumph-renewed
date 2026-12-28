package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.combat.HullModEffect;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The right side of the museum for a set: its hullmod on top, its ships below. */
final class SetPage {

    private static final float GAP = 10f, HEAD_H = 20f, ICON = 48f, MOD_H = 90f, NAME_H = 50f;

    private SetPage() {
    }

    /** Fills the panel. A click on a ship's card reports the ship to the plugin. */
    static void fill(CustomPanelAPI panel, BaseCustomUIPanelPlugin clicks, ShipSets.ShipSet set, Set<String> shown, float w, float h) {
        Color base = Misc.getBasePlayerColor(), dark = Misc.getDarkPlayerColor();
        Color gray = Misc.getGrayColor(), high = Misc.getHighlightColor();
        HullModSpecAPI mod = set.hullmod;
        boolean unlocked = set.unlocked();

        TooltipMakerAPI top = panel.createUIElement(w, HEAD_H + MOD_H, false);
        top.addSectionHeading(set.name, base, dark, Alignment.MID, w - 10f, 0f);
        top.addImage(mod.getSpriteName(), ICON, ICON, 0f);
        top.getPrev().getPosition().inTL(4f, HEAD_H + GAP + 4f);
        panel.addUIElement(top).inTL(0f, 0f);

        TooltipMakerAPI about = panel.createUIElement(w - ICON - GAP * 2f, MOD_H, false);
        about.addPara("Hullmod: %s", 0f, base, mod.getDisplayName());
        List<String> numbers = new ArrayList<>();
        HullModEffect effect = mod.getEffect();
        for (int i = 0; effect.getDescriptionParam(i, HullSize.FRIGATE) != null; i++) numbers.add(effect.getDescriptionParam(i, HullSize.FRIGATE));
        about.addPara(mod.getDescriptionFormat(), 4f, high, numbers.toArray(new String[0]));
        about.addPara("Ordnance points: %s", 4f, high, mod.getFrigateCost() + "/" + mod.getDestroyerCost() + "/"
                + mod.getCruiserCost() + "/" + mod.getCapitalCost());
        if (unlocked) about.addPara("Unlocked", Misc.getPositiveHighlightColor(), 4f);
        else if (set.size() == 0) about.addPara("Needs one of these mods", gray, 4f);
        else about.addPara("Ships on display: %s", 4f, high, set.shown(shown) + " of " + set.size());
        panel.addUIElement(about).inTL(ICON + GAP * 2f, HEAD_H + GAP);

        int count = set.ships.size();
        float y = HEAD_H + GAP + MOD_H + GAP;
        float cardW = (w - GAP * (count - 1)) / count, cardH = Math.min(h - y, cardW + NAME_H + 20f);
        for (int i = 0; i < count; i++) {
            UniqueShips.Entry ship = set.ships.get(i);
            boolean here = ship.hull != null && shown.contains(ship.id);
            CustomPanelAPI card = panel.createCustomPanel(cardW, cardH, clicks);
            TooltipMakerAPI t = card.createUIElement(cardW, cardH, false);
            ButtonAPI all = t.addAreaCheckbox("", ship, dark, new Color(0, 0, 0, 0), base, cardW, cardH, 0f);
            all.getPosition().inTL(0f, 0f);
            if (ship.hull == null) {
                Museum.missingTooltip(t, all, ship);
            } else {
                SpriteAPI sprite = Global.getSettings().getSprite(ship.hull.getSpriteName());
                float room = Math.min(cardW, cardH - NAME_H) - 30f;
                // Never larger than the picture itself: it would blur.
                float scale = Math.min(1f, room / Math.max(sprite.getWidth(), sprite.getHeight()));
                float iw = sprite.getWidth() * scale, ih = sprite.getHeight() * scale;
                t.addImage(ship.hull.getSpriteName(), iw, ih, 0f);
                t.getPrev().getPosition().inTL((cardW - iw) / 2f, (cardH - NAME_H - ih) / 2f);
            }
            LabelAPI name = t.addPara(ship.name, here ? base : gray, 0f);
            name.setAlignment(Alignment.MID);
            name.getPosition().inTL(0f, cardH - NAME_H + 6f);
            LabelAPI state = t.addPara(Museum.state(ship, here), here ? high : gray, 0f);
            state.setAlignment(Alignment.MID);
            state.getPosition().inTL(0f, cardH - NAME_H + 24f);
            card.addUIElement(t).inTL(0f, 0f);
            card.addComponent(card.createCustomPanel(cardW, cardH - NAME_H, new Museum.Frame(!here))).inTL(0f, 0f);
            panel.addComponent(card).inTL(i * (cardW + GAP), y);
        }
    }
}
