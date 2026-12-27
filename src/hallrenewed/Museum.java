package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomDialogDelegate;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.loading.Description;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.BaseTooltipCreator;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipLocation;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The museum: the ships in a list on the left, the chosen one on the right, in 3D when it is on display and
 * has a model, else as its normal picture.
 */
final class Museum extends BaseCustomDialogDelegate {

    private static final float GAP = 10f, HEAD_H = 20f, TAB_H = 26f, LIST_W = 340f, ROW_H = 40f, ICON = 32f;
    private static final float SCROLLBAR = 20f, CARD_H = 190f, FACTS_W = 290f;
    private static final String TAB_SHOWN = "tab_shown", TAB_ALL = "tab_all";

    private final float width = Math.min(1500f, Global.getSettings().getScreenWidth() - 120f);
    private final float height = Math.min(900f, Global.getSettings().getScreenHeight() - 140f);
    private final Color base = Misc.getBasePlayerColor(), dark = Misc.getDarkPlayerColor();

    /** Row id to the donated ship. */
    private final Map<String, FleetMemberAPI> shown = new HashMap<>();
    private final List<ButtonAPI> rows = new ArrayList<>();
    private final List<UniqueShips.Entry> rowShips = new ArrayList<>();
    private final Panel plugin = new Panel();

    private CustomPanelAPI root, list, detail;
    private ButtonAPI tabShown, tabAll;
    private boolean all, closed;
    private UniqueShips.Entry selected;
    private ShipView view;
    private Object pressed;
    private boolean modelFailed;

    Museum() {
        for (FleetMemberAPI ship : Exhibits.all()) shown.put(UniqueShips.idOf(ship.getHullSpec()), ship);
        all = shown.isEmpty();
    }

    float width() {
        return width;
    }

    float height() {
        return height;
    }

    @Override
    public void createCustomDialog(CustomPanelAPI panel, CustomDialogCallback callback) {
        root = panel;
        TooltipMakerAPI tabs = panel.createUIElement(LIST_W, TAB_H, false);
        float w = (LIST_W - GAP) / 2f;
        tabShown = tabs.addButton("On display (" + shown.size() + ")", TAB_SHOWN, base, dark, Alignment.MID, CutStyle.TL_BR, w, TAB_H, 0f);
        tabShown.getPosition().inTL(0f, 0f);
        tabAll = tabs.addButton("All ships (" + UniqueShips.all().size() + ")", TAB_ALL, base, dark, Alignment.MID, CutStyle.TL_BR, w, TAB_H, 0f);
        tabAll.getPosition().inTL(w + GAP, 0f);
        panel.addUIElement(tabs).inTL(0f, 0f);
        buildList();
    }

    @Override
    public boolean hasCancelButton() {
        return false;
    }

    @Override
    public String getConfirmText() {
        return "Close";
    }

    @Override
    public void customDialogConfirm() {
        close();
    }

    @Override
    public void customDialogCancel() {
        close();
    }

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() {
        return plugin;
    }

    private void close() {
        closed = true;
        stopView();
    }

    private void stopView() {
        if (view != null) view.stop();
        view = null;
    }

    // The list.

    private void buildList() {
        if (list != null) root.removeComponent(list);
        rows.clear();
        rowShips.clear();
        tabShown.setEnabled(all);
        tabAll.setEnabled(!all);

        // By mod: installed ones first, in the file's order.
        Map<String, List<UniqueShips.Entry>> groups = new LinkedHashMap<>();
        for (int pass = 0; pass < 2; pass++) {
            for (UniqueShips.Entry ship : UniqueShips.all()) {
                if ((ship.hull != null) != (pass == 0)) continue;
                if (all || shown.containsKey(ship.id)) groups.computeIfAbsent(ship.mod, k -> new ArrayList<>()).add(ship);
            }
        }

        float viewH = height - TAB_H - GAP;
        float w = LIST_W - SCROLLBAR;
        list = root.createCustomPanel(LIST_W, viewH, plugin.child());
        TooltipMakerAPI t = list.createUIElement(LIST_W, viewH, true);
        if (groups.isEmpty()) t.addPara("The Hall is empty. Talk to Isa to donate a ship.", Misc.getGrayColor(), 10f);
        t.addSpacer(0f);
        boolean first = true;
        for (Map.Entry<String, List<UniqueShips.Entry>> group : groups.entrySet()) {
            // The game adds 10 to a heading's width, and 5 to one that follows something moved by hand.
            t.addSectionHeading(group.getKey(), base, dark, Alignment.MID, first ? w - 10f : w - 5f, first ? 0f : 10f);
            t.addSpacer(4f);
            first = false;
            for (UniqueShips.Entry ship : group.getValue()) addRow(t, ship, w);
        }
        list.addUIElement(t).inTL(0f, 0f);
        root.addComponent(list).inTL(0f, TAB_H + GAP);

        UniqueShips.Entry next = rowShips.contains(selected) ? selected : null;
        if (next == null) for (UniqueShips.Entry ship : rowShips) if (next == null && ship.hull != null) next = ship;
        select(next);
    }

    private void addRow(TooltipMakerAPI t, UniqueShips.Entry ship, float w) {
        boolean here = shown.containsKey(ship.id);
        Color gray = Misc.getGrayColor();
        float y = t.getHeightSoFar();
        Color lit = new Color(base.getRed(), base.getGreen(), base.getBlue(), 70);
        ButtonAPI row = t.addAreaCheckbox("", rows.size(), dark, new Color(0, 0, 0, 0), lit, w, ROW_H, 0f);
        row.getPosition().inTL(0f, y);
        if (ship.hull == null) {
            row.setEnabled(false);
            row.setShowTooltipWhileInactive(true);
            t.addTooltipTo(new BaseTooltipCreator() {
                @Override
                public float getTooltipWidth(Object param) {
                    return 300f;
                }

                @Override
                public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object param) {
                    tooltip.addPara(missing(ship), 0f);
                }
            }, row, TooltipLocation.RIGHT);
        } else {
            SpriteAPI sprite = Global.getSettings().getSprite(ship.hull.getSpriteName());
            float scale = ICON / Math.max(sprite.getWidth(), sprite.getHeight());
            float iw = sprite.getWidth() * scale, ih = sprite.getHeight() * scale;
            t.addImage(ship.hull.getSpriteName(), iw, ih, 0f);
            t.getPrev().getPosition().inTL(6f + (ICON - iw) / 2f, y + (ROW_H - ih) / 2f);
        }
        float x = ICON + 14f;
        LabelAPI name = t.addPara(ship.name, here ? base : gray, 0f);
        name.getPosition().inTL(x, y + 3f);
        String second = ship.hull == null ? "Not installed" : here ? "On display" : "Not in the Hall";
        LabelAPI state = t.addPara(second, here ? Misc.getHighlightColor() : gray, 0f);
        state.getPosition().inTL(x, y + ROW_H / 2f + 1f);
        t.addSpacer(0f).getPosition().inTL(0f, y + ROW_H + 2f);
        t.setHeightSoFar(y + ROW_H + 2f);
        rows.add(row);
        rowShips.add(ship);
    }

    private static String missing(UniqueShips.Entry ship) {
        return "You don't have " + ship.mod + " installed";
    }

    // The chosen ship.

    private void select(UniqueShips.Entry ship) {
        if (ship != selected) modelFailed = false;
        selected = ship;
        for (int i = 0; i < rows.size(); i++) rows.get(i).setChecked(rowShips.get(i) == ship);
        // The old ship goes before the new one loads: never two in memory.
        stopView();
        if (detail != null) root.removeComponent(detail);
        detail = null;
        if (ship == null) return;

        float w = width - LIST_W - GAP;
        float viewH = height - HEAD_H - CARD_H - GAP * 2f;
        FleetMemberAPI member = shown.get(ship.id);
        detail = root.createCustomPanel(w, height, plugin.child());

        TooltipMakerAPI head = detail.createUIElement(w, HEAD_H, false);
        head.addSectionHeading(member == null ? ship.name : member.getShipName() + ", " + ship.name, base, dark, Alignment.MID, w - 10f, 0f);
        detail.addUIElement(head).inTL(0f, 0f);

        String model = member == null || modelFailed ? null : ShipModel.nameFor(ship.id);
        CustomPanelAPI frame = detail.createCustomPanel(w, viewH, new Frame(member == null));
        if (model != null) {
            view = new ShipView(model, () -> pressed = Boolean.TRUE);
            detail.addComponent(detail.createCustomPanel(w, viewH, view)).inTL(0f, HEAD_H + GAP);
        } else {
            addPicture(member == null ? example(ship.hull) : member, w, viewH);
        }
        detail.addComponent(frame).inTL(0f, HEAD_H + GAP);

        addCard(ship, member, model != null, w);
        root.addComponent(detail).inTL(LIST_W + GAP, 0f);
    }

    /** The game's own picture of the ship, with its modules in place. */
    private void addPicture(FleetMemberAPI ship, float w, float viewH) {
        float size = Math.min(viewH - 20f, 520f);
        TooltipMakerAPI t = detail.createUIElement(size, size, false);
        t.addShipList(1, 1, size, base, Collections.singletonList(ship), 0f);
        detail.addUIElement(t).inTL((w - size) / 2f, HEAD_H + GAP + (viewH - size) / 2f);
    }

    /** A ship of this kind to show the picture of. One of its variants, because the bare hull has no modules. */
    private static FleetMemberAPI example(ShipHullSpecAPI hull) {
        List<String> variants = Global.getSettings().getHullIdToVariantListMap().get(hull.getHullId());
        String id = variants == null || variants.isEmpty() ? hull.getHullId() + "_Hull" : variants.get(0);
        FleetMemberAPI ship = Global.getFactory().createFleetMember(FleetMemberType.SHIP, id);
        ship.setShipName(hull.getHullName());
        ship.getRepairTracker().setCR(0.7f);
        return ship;
    }

    private void addCard(UniqueShips.Entry ship, FleetMemberAPI member, boolean model, float w) {
        Color h = Misc.getHighlightColor();
        TooltipMakerAPI facts = detail.createUIElement(FACTS_W, CARD_H, false);
        if (member == null) facts.addPara("Not in the Hall", Misc.getGrayColor(), 0f);
        else facts.addPara("Credits a month: %s", 0f, h, Misc.getWithDGS(Exhibits.credits(member)));
        facts.addPara("Size: %s", 4f, h, Misc.getHullSizeStr(ship.hull.getHullSize()));
        facts.addPara("Design type: %s", 4f, h, ship.hull.getManufacturer());
        facts.addPara("From: %s", 4f, h, ship.mod);
        if (model) facts.addPara("Drag to turn it, scroll to zoom.", Misc.getGrayColor(), 14f);
        float top = height - CARD_H;
        detail.addUIElement(facts).inTL(0f, top);

        TooltipMakerAPI about = detail.createUIElement(w - FACTS_W - GAP, CARD_H, true);
        Description text = Global.getSettings().getDescription(ship.hull.getDescriptionId(), Description.Type.SHIP);
        if (text != null && text.hasText1()) about.addPara("%s", 0f, Misc.getTextColor(), text.getText1());
        detail.addUIElement(about).inTL(FACTS_W + GAP, top);
    }

    private void act(Object button) {
        if (closed) return;
        if (Boolean.TRUE.equals(button)) {
            modelFailed = true;
            select(selected);
        } else if (TAB_SHOWN.equals(button) || TAB_ALL.equals(button)) {
            all = TAB_ALL.equals(button);
            buildList();
        } else if (button instanceof Integer) {
            select(rowShips.get((Integer) button));
        }
    }

    /** Clicks wait for the next step, so a list is never rebuilt while it handles its own click. */
    private final class Panel extends BaseCustomUIPanelPlugin {

        CustomUIPanelPlugin child() {
            return new BaseCustomUIPanelPlugin() {
                @Override
                public void buttonPressed(Object button) {
                    pressed = button;
                }
            };
        }

        @Override
        public void buttonPressed(Object button) {
            pressed = button;
        }

        @Override
        public void advance(float amount) {
            Object button = pressed;
            pressed = null;
            if (button != null) act(button);
        }

        /** A darker backdrop, and the chosen row's fill, cut to the part of the list on screen: a clear checkbox draws none. */
        @Override
        public void renderBelow(float alpha) {
            if (root == null) return;
            PositionAPI whole = root.getPosition();
            fill(whole.getX() - 9f, whole.getY() - 9f, whole.getWidth() + 18f, whole.getHeight() + 18f, Color.BLACK, 0.8f * alpha);
            int index = rowShips.indexOf(selected);
            if (list == null || index < 0) return;
            PositionAPI view = list.getPosition(), row = rows.get(index).getPosition();
            float bottom = Math.max(row.getY(), view.getY());
            float top = Math.min(row.getY() + row.getHeight(), view.getY() + view.getHeight());
            if (top > bottom) fill(row.getX(), bottom, row.getWidth(), top - bottom, dark, 0.9f * alpha);
        }
    }

    /** The thin border of the picture. Ships that are not in the Hall are dimmed. */
    private final class Frame extends BaseCustomUIPanelPlugin {
        private final boolean dim;
        private PositionAPI position;

        Frame(boolean dim) {
            this.dim = dim;
        }

        @Override
        public void positionChanged(PositionAPI position) {
            this.position = position;
        }

        @Override
        public void render(float alpha) {
            if (position == null) return;
            float x = position.getX(), y = position.getY(), w = position.getWidth(), h = position.getHeight();
            if (dim) fill(x, y, w, h, Color.BLACK, 0.65f * alpha);
            fill(x, y, w, 1f, dark, alpha);
            fill(x, y + h - 1f, w, 1f, dark, alpha);
            fill(x, y, 1f, h, dark, alpha);
            fill(x + w - 1f, y, 1f, h, dark, alpha);
        }
    }

    private static void fill(float x, float y, float w, float h, Color c, float alpha) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, alpha);
        GL11.glRectf(x, y, x + w, y + h);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
