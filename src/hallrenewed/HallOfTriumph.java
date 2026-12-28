package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.comm.CommMessageAPI.MessageClickAction;
import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI.MarketInteractionMode;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.MutableStat;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.econ.impl.ConstructionQueue.ConstructionQueueItem;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.Items;
import com.fs.starfarer.api.impl.campaign.ids.Strings;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.impl.campaign.intel.MessageIntel;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import java.awt.Color;

/**
 * The Hall of Triumph building: earns credits and story points from the donated ships.
 * This class is written into saves, so its name must not change.
 */
public class HallOfTriumph extends BaseIndustry {

    public static final String ID = "htr_hall_of_triumph";
    public static final String OMEGA_MOD = "omega_core_everywhere";

    static final String[] NEEDS = {Commodities.CREW, Commodities.SUPPLIES, Commodities.HEAVY_MACHINERY};

    static final float ALPHA_BONUS = 0.25f;
    static final float IMPROVE_BONUS = 0.25f;
    static final float HOLOSUITE_BONUS = 0.5f;
    static final float ENGINE_BONUS = 0.25f;
    static final float OMEGA_MULT = 2f;

    /** Days for one story point: 180, 10 less per ship, no less than 60. Bonuses go down to 30. */
    static final float DAYS_BASE = 180f;
    static final float DAYS_PER_SHIP = 10f;
    static final float DAYS_MIN_SHIPS = 60f;
    static final float DAYS_MIN = 30f;

    /** How much of the next story point is done, 0 to 1. */
    protected float storyProgress = 0f;

    @Override
    public void apply() {
        super.apply(true);
        for (String id : NEEDS) demand(id, 1);
        applyCredits();
        if (!isFunctional()) unapply();
    }

    private void applyCredits() {
        MutableStat income = getIncome();
        int base = isFunctional() && market.isPlayerOwned() ? Exhibits.baseCredits() : 0;
        flat(income, 0, base, "Ships on display");
        flat(income, 1, hasAlpha() ? base * ALPHA_BONUS : 0, "Alpha core");
        flat(income, 2, isImproved() ? base * IMPROVE_BONUS : 0, "Improvements");
        flat(income, 3, hasItem(Items.DEALMAKER_HOLOSUITE) ? base * HOLOSUITE_BONUS : 0, "Dealmaker holosuite");
        mult(income, 4, base > 0 && hasOmega() ? OMEGA_MULT : 1f, "Omega core");
        mult(income, 5, base > 0 ? shortageMult() : 1f, "Shortage");
    }

    private void flat(MutableStat stat, int index, float value, String text) {
        if (value > 0) stat.modifyFlat(getModId(index), value, text);
        else stat.unmodifyFlat(getModId(index));
    }

    private void mult(MutableStat stat, int index, float value, String text) {
        if (value != 1f) stat.modifyMult(getModId(index), value, text);
        else stat.unmodifyMult(getModId(index));
    }

    /** Each good that is short takes a third off. */
    private float shortageMult() {
        int missing = 0;
        for (String id : NEEDS) if (getMaxDeficit(id).two > 0) missing++;
        return missing >= NEEDS.length ? 0f : 1f - missing / (float) NEEDS.length;
    }

    private boolean hasAlpha() {
        return Commodities.ALPHA_CORE.equals(aiCoreId);
    }

    private boolean hasOmega() {
        return isOmega(aiCoreId);
    }

    private static boolean isOmega(String coreId) {
        return Commodities.OMEGA_CORE.equals(coreId) && Global.getSettings().getModManager().isModEnabled(OMEGA_MOD);
    }

    private boolean hasItem(String id) {
        return special != null && id.equals(special.getId());
    }

    /** Days one story point takes right now, or 0 when none is being earned. */
    public float getStoryPointDays() {
        int ships = Exhibits.count();
        if (ships <= 0 || !isFunctional() || !market.isPlayerOwned()) return 0f;
        float speed = 1f;
        if (hasAlpha()) speed += ALPHA_BONUS;
        if (isImproved()) speed += IMPROVE_BONUS;
        if (hasItem(Items.CRYOARITHMETIC_ENGINE)) speed += ENGINE_BONUS;
        if (hasOmega()) speed *= OMEGA_MULT;
        float full = Math.max(DAYS_MIN, Math.max(DAYS_MIN_SHIPS, DAYS_BASE - DAYS_PER_SHIP * ships) / speed);
        float shortage = shortageMult();
        return shortage <= 0f ? 0f : full / shortage;
    }

    public float getStoryProgress() {
        return storyProgress;
    }

    @Override
    public void advance(float amount) {
        super.advance(amount);
        if (market.isPlayerOwned() && (!isBuilding() || isUpgrading())) Isa.workAt(market);
        else Isa.leave(market);
        float days = getStoryPointDays();
        if (days <= 0f) return;
        storyProgress += Global.getSector().getClock().convertToDays(amount) / days;
        if (storyProgress < 1f) return;
        storyProgress -= 1f;
        // Not addStoryPoints: that announces the point a second time, without saying where it came from.
        MutableCharacterStatsAPI player = Global.getSector().getPlayerStats();
        player.setStoryPoints(player.getStoryPoints() + 1);

        MessageIntel message = new MessageIntel(getCurrentName() + " at " + market.getName(), Misc.getBasePlayerColor());
        message.addLine(BaseIntelPlugin.BULLET + "%s", Misc.getTextColor(),
                new String[]{"+1 " + Misc.STORY + " point"}, Misc.getStoryOptionColor());
        message.setIcon(Global.getSector().getPlayerFaction().getCrest());
        message.setSound(BaseIntelPlugin.getSoundStandardUpdate());
        Global.getSector().getCampaignUI().addMessage(message, MessageClickAction.COLONY_INFO, market);
    }

    @Override
    public void notifyBeingRemoved(MarketInteractionMode mode, boolean forUpgrade) {
        super.notifyBeingRemoved(mode, forUpgrade);
        if (!forUpgrade) Isa.leave(market);
    }

    /** Raids, saboteurs and inspections never close the Hall. The spec's "unraidable" tag hides it from raid targets. */
    @Override
    public boolean canBeDisrupted() {
        return false;
    }

    // One Hall for the whole faction.

    private boolean builtElsewhere() {
        for (MarketAPI other : Misc.getPlayerMarkets(true)) {
            for (Industry industry : other.getIndustries()) {
                if (industry != this && ID.equals(industry.getId())) return true;
            }
            if (other.getId().equals(market.getId()) || other.getConstructionQueue() == null) continue;
            for (ConstructionQueueItem item : other.getConstructionQueue().getItems()) {
                if (ID.equals(item.id)) return true;
            }
        }
        return false;
    }

    @Override
    public boolean isAvailableToBuild() {
        return super.isAvailableToBuild() && !builtElsewhere();
    }

    @Override
    public String getUnavailableReason() {
        return builtElsewhere() ? "You already have a Hall of Triumph" : super.getUnavailableReason();
    }

    // Tooltip.

    @Override
    protected void addPostDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        float pad = 10f;
        Color h = Misc.getHighlightColor();
        if (mode != IndustryTooltipMode.NORMAL) {
            tooltip.addPara("Credits a month per ship: frigate %s, destroyer %s, cruiser %s, capital %s.", pad, h,
                    "750", "1,500", "3,000", "6,000");
            tooltip.addPara("One %s point every %s days, down to %s with more ships.", pad,
                    new Color[]{Misc.getStoryOptionColor(), h, h}, Misc.STORY, "170", "60");
            return;
        }
        if (!isFunctional()) return;
        tooltip.addPara("Ships on display: %s", pad, h, "" + Exhibits.count());
        if (Exhibits.count() == 0) {
            tooltip.addPara("Talk to Isa in the comm directory to donate a ship.", pad);
            return;
        }
        float days = getStoryPointDays();
        if (days <= 0f) {
            tooltip.addPara("Next " + Misc.STORY + " point: %s", pad, Misc.getNegativeHighlightColor(), "stopped by shortages");
        } else {
            int left = Math.max(1, (int) Math.ceil((1f - storyProgress) * days - 0.01f));
            tooltip.addPara("Next " + Misc.STORY + " point: %s", pad, h, left + (left == 1 ? " day" : " days"));
        }
    }

    @Override
    protected boolean hasPostDemandSection(boolean hasDemand, IndustryTooltipMode mode) {
        return false;
    }

    @Override
    protected void addPostDemandSection(TooltipMakerAPI tooltip, boolean hasDemand, IndustryTooltipMode mode) {
        if (!hasDemand) return;
        tooltip.addPara("Each missing good: %s credits and " + Misc.STORY + " point speed.", 10f,
                Misc.getNegativeHighlightColor(), "-33%");
    }

    // AI cores. Gamma and beta keep the game's own effects and text.

    @Override
    protected void applyAlphaCoreSupplyAndDemandModifiers() {
        demandReduction.modifyFlat(getModId(0), DEMAND_REDUCTION, "Alpha core");
    }

    @Override
    protected void updateAICoreToSupplyAndDemandModifiers() {
        super.updateAICoreToSupplyAndDemandModifiers();
        if (hasOmega()) demandReduction.modifyFlat(getModId(0), DEMAND_REDUCTION, "Omega core");
    }

    @Override
    protected void addAlphaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        addCoreText(tooltip, mode, Commodities.ALPHA_CORE, "Alpha-level AI core", "+25%");
    }

    @Override
    protected void addUnknownCoreDescription(String coreId, TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        if (isOmega(coreId)) addCoreText(tooltip, mode, coreId, "Omega core", Strings.X + "2");
        else super.addUnknownCoreDescription(coreId, tooltip, mode);
    }

    private void addCoreText(TooltipMakerAPI tooltip, AICoreDescriptionMode mode, String coreId, String name, String bonus) {
        boolean listed = mode == AICoreDescriptionMode.MANAGE_CORE_DIALOG_LIST || mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP;
        boolean icon = mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP || mode == AICoreDescriptionMode.MANAGE_CORE_TOOLTIP;
        TooltipMakerAPI text = tooltip;
        if (icon) {
            CommoditySpecAPI core = Global.getSettings().getCommoditySpec(coreId);
            text = tooltip.beginImageWithText(core.getIconName(), 48);
        }
        text.addPara(name + (listed ? ". " : " currently assigned. ")
                        + "Reduces upkeep cost by %s. Reduces demand by %s unit. Credits and " + Misc.STORY + " point speed %s.",
                icon ? 0f : 10f, Misc.getHighlightColor(),
                Math.round((1f - UPKEEP_MULT) * 100f) + "%", "" + DEMAND_REDUCTION, bonus);
        if (icon) tooltip.addImageWithText(10f);
    }

    // Improvement with story points.

    @Override
    public boolean canImprove() {
        return true;
    }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        info.addPara("Credits and " + Misc.STORY + " point speed %s.", 0f, Misc.getHighlightColor(), "+25%");
        info.addSpacer(10f);
        super.addImproveDesc(info, mode);
    }
}
