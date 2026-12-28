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

/** The right side of the museum for a set: its hullmod on top, its ships below, in rows that scroll. */
final class SetPage {

    private static final float GAP = 10f, HEAD_H = 20f, ICON = 48f, MOD_H = 90f, LINE_H = 20f, NAME_H = 50f, SCROLLBAR = 20f;

    private SetPage() {
    }

    /** Fills the panel. A click on a ship's card reports the ship to the plugin. */
    static void fill(CustomPanelAPI panel, BaseCustomUIPanelPlugin clicks, ShipSets.ShipSet set, Set<String> shown, float w, float h) {
        TooltipMakerAPI top = panel.createUIElement(w, HEAD_H, false);
        top.addSectionHeading(set.name, Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(), Alignment.MID, w - 10f, 0f);
        panel.addUIElement(top).inTL(0f, 0f);
        float y = HEAD_H + GAP;
        y += (set.hullmod == null ? addCount(panel, set, shown, w, y) : addHullmod(panel, set, shown, w, y)) + GAP;
        addShips(panel, clicks, set, shown, w, h - y, y);
    }

    private static float addCount(CustomPanelAPI panel, ShipSets.ShipSet set, Set<String> shown, float w, float y) {
        TooltipMakerAPI t = panel.createUIElement(w, LINE_H, false);
        addCount(t, set, shown, 0f);
        panel.addUIElement(t).inTL(0f, y);
        return LINE_H;
    }

    private static void addCount(TooltipMakerAPI t, ShipSets.ShipSet set, Set<String> shown, float pad) {
        Color high = Misc.getHighlightColor();
        String count = set.shown(shown) + " of " + set.size();
        if (set.size() == 0) t.addPara("You don't have " + set.name + " installed", Misc.getGrayColor(), pad);
        else if (set.hullmod == null) t.addPara("Ships on display: %s", pad, high, count);
        else if (set.unlocked()) t.addPara("Ships on display: %s. Hullmod unlocked", pad, high, count);
        else t.addPara("Ships on display: %s. Needed for the hullmod: %s", pad, high, count, "" + set.needed());
    }

    private static float addHullmod(CustomPanelAPI panel, ShipSets.ShipSet set, Set<String> shown, float w, float y) {
        HullModSpecAPI mod = set.hullmod;
        Color high = Misc.getHighlightColor();
        TooltipMakerAPI icon = panel.createUIElement(ICON, ICON, false);
        icon.addImage(mod.getSpriteName(), ICON, ICON, 0f);
        icon.getPrev().getPosition().inTL(0f, 0f);
        panel.addUIElement(icon).inTL(4f, y + 4f);

        TooltipMakerAPI about = panel.createUIElement(w - ICON - GAP * 2f, MOD_H, false);
        about.addPara("Hullmod: %s", 0f, Misc.getBasePlayerColor(), mod.getDisplayName());
        List<String> numbers = new ArrayList<>();
        HullModEffect effect = mod.getEffect();
        for (int i = 0; effect.getDescriptionParam(i, HullSize.FRIGATE) != null; i++) numbers.add(effect.getDescriptionParam(i, HullSize.FRIGATE));
        about.addPara(mod.getDescriptionFormat(), 4f, high, numbers.toArray(new String[0]));
        about.addPara("Ordnance points: %s", 4f, high, mod.getFrigateCost() + "/" + mod.getDestroyerCost() + "/"
                + mod.getCruiserCost() + "/" + mod.getCapitalCost());
        addCount(about, set, shown, 4f);
        panel.addUIElement(about).inTL(ICON + GAP * 2f, y);
        return MOD_H;
    }

    private static void addShips(CustomPanelAPI panel, BaseCustomUIPanelPlugin clicks, ShipSets.ShipSet set, Set<String> shown,
                                 float w, float viewH, float y) {
        int count = set.ships.size();
        int columns = count <= 3 ? 3 : count == 4 ? 4 : count <= 10 ? 5 : 6;
        int rows = (count + columns - 1) / columns;
        float inner = w - SCROLLBAR;
        float cardW = (inner - GAP * (columns - 1)) / columns, cardH = Math.min(viewH - GAP, cardW + NAME_H);
        TooltipMakerAPI list = panel.createUIElement(w, viewH, true);
        for (int r = 0; r < rows; r++) {
            CustomPanelAPI row = panel.createCustomPanel(inner, cardH, null);
            for (int c = 0; c < columns && r * columns + c < count; c++) {
                UniqueShips.Entry ship = set.ships.get(r * columns + c);
                row.addComponent(card(panel, clicks, ship, shown, cardW, cardH)).inTL(c * (cardW + GAP), 0f);
            }
            list.addCustom(row, r == 0 ? 0f : GAP);
        }
        panel.addUIElement(list).inTL(-5f, y);
    }

    private static CustomPanelAPI card(CustomPanelAPI panel, BaseCustomUIPanelPlugin clicks, UniqueShips.Entry ship, Set<String> shown,
                                       float w, float h) {
        Color base = Misc.getBasePlayerColor(), gray = Misc.getGrayColor();
        boolean here = ship.hull != null && shown.contains(ship.id);
        CustomPanelAPI card = panel.createCustomPanel(w, h, clicks);
        TooltipMakerAPI t = card.createUIElement(w, h, false);
        ButtonAPI all = t.addAreaCheckbox("", ship, Misc.getDarkPlayerColor(), new Color(0, 0, 0, 0), base, w, h, 0f);
        all.getPosition().inTL(0f, 0f);
        if (ship.hull == null) {
            Museum.missingTooltip(t, all, ship);
        } else {
            SpriteAPI sprite = Global.getSettings().getSprite(ship.hull.getSpriteName());
            float room = Math.min(w, h - NAME_H) - 30f;
            // Never larger than the picture itself: it would blur.
            float scale = Math.min(1f, room / Math.max(sprite.getWidth(), sprite.getHeight()));
            float iw = sprite.getWidth() * scale, ih = sprite.getHeight() * scale;
            t.addImage(ship.hull.getSpriteName(), iw, ih, 0f);
            t.getPrev().getPosition().inTL((w - iw) / 2f, (h - NAME_H - ih) / 2f);
        }
        LabelAPI name = t.addPara("%s", 0f, here ? base : gray, here ? base : gray, t.shortenString(ship.name, w - 10f));
        name.setAlignment(Alignment.MID);
        name.getPosition().inTL(0f, h - NAME_H + 6f);
        LabelAPI state = t.addPara(Museum.state(ship, here), here ? Misc.getHighlightColor() : gray, 0f);
        state.setAlignment(Alignment.MID);
        state.getPosition().inTL(0f, h - NAME_H + 24f);
        card.addUIElement(t).inTL(0f, 0f);
        card.addComponent(card.createCustomPanel(w, h - NAME_H, new Museum.Frame(!here))).inTL(0f, 0f);
        return card;
    }
}
