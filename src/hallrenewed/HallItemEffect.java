package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.SpecialItemSpecAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.InstallableItemEffect;
import com.fs.starfarer.api.impl.campaign.econ.impl.ItemEffectsRepo;
import com.fs.starfarer.api.impl.campaign.ids.Items;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets a colony item from the game go into the Hall as well. In the Hall it has the Hall's own effect
 * (HallOfTriumph works that out itself), everywhere else it stays exactly as it was.
 */
public class HallItemEffect implements InstallableItemEffect {

    private final InstallableItemEffect original;
    private final String text;
    private final String bonus;

    private HallItemEffect(InstallableItemEffect original, String text, String bonus) {
        this.original = original;
        this.text = text;
        this.bonus = bonus;
    }

    /** Safe to call more than once. */
    public static void install() {
        open(Items.DEALMAKER_HOLOSUITE, "Credits %s.", "+50%");
        open(Items.CRYOARITHMETIC_ENGINE, Misc.ucFirst(Misc.STORY) + " point speed %s.", "+25%");
    }

    private static void open(String itemId, String text, String bonus) {
        SpecialItemSpecAPI spec = Global.getSettings().getSpecialItemSpec(itemId);
        InstallableItemEffect effect = ItemEffectsRepo.ITEM_EFFECTS.get(itemId);
        if (spec == null || effect == null) return;
        if (!(effect instanceof HallItemEffect)) {
            ItemEffectsRepo.ITEM_EFFECTS.put(itemId, new HallItemEffect(effect, text, bonus));
        }
        String fitsIn = spec.getParams() == null ? "" : spec.getParams();
        if (!fitsIn.contains(HallOfTriumph.ID)) {
            spec.setParams(fitsIn.isEmpty() ? HallOfTriumph.ID : fitsIn + ", " + HallOfTriumph.ID);
        }
    }

    private static boolean isHall(Industry industry) {
        return industry instanceof HallOfTriumph;
    }

    @Override
    public void apply(Industry industry) {
        if (!isHall(industry)) original.apply(industry);
    }

    @Override
    public void unapply(Industry industry) {
        if (!isHall(industry)) original.unapply(industry);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI info, SpecialItemData data,
                                   InstallableItemDescriptionMode mode) {
        if (!isHall(industry)) {
            original.addItemDescription(industry, info, data, mode);
            if (industry == null) {
                info.addPara("In the Hall of Triumph: " + Misc.lcFirst(text), 10f, Misc.getHighlightColor(), bonus);
            }
            return;
        }
        String name = Misc.ucFirst(Global.getSettings().getSpecialItemSpec(data.getId()).getName().toLowerCase());
        String pre = "";
        if (mode == InstallableItemDescriptionMode.MANAGE_ITEM_DIALOG_LIST
                || mode == InstallableItemDescriptionMode.INDUSTRY_TOOLTIP) {
            pre = name + ". ";
        } else if (mode == InstallableItemDescriptionMode.MANAGE_ITEM_DIALOG_INSTALLED
                || mode == InstallableItemDescriptionMode.INDUSTRY_MENU_TOOLTIP) {
            pre = name + " currently installed. ";
        }
        info.addPara(pre + text, mode == InstallableItemDescriptionMode.INDUSTRY_MENU_TOOLTIP ? 10f : 0f,
                Misc.getHighlightColor(), bonus);
    }

    @Override
    public List<String> getUnmetRequirements(Industry industry) {
        return isHall(industry) ? new ArrayList<>() : original.getUnmetRequirements(industry);
    }

    @Override
    public List<String> getUnmetRequirements(Industry industry, boolean checkSurveyed) {
        return isHall(industry) ? new ArrayList<>() : original.getUnmetRequirements(industry, checkSurveyed);
    }

    @Override
    public List<String> getRequirements(Industry industry) {
        return isHall(industry) ? new ArrayList<>() : original.getRequirements(industry);
    }

    @Override
    public String getSpecialNotesName() {
        return original.getSpecialNotesName();
    }

    @Override
    public List<String> getSpecialNotes(Industry industry) {
        return isHall(industry) ? null : original.getSpecialNotes(industry);
    }

    @Override
    public Set<String> getConditionsRelatedToRequirements(Industry industry) {
        return isHall(industry) ? new LinkedHashSet<>() : original.getConditionsRelatedToRequirements(industry);
    }
}
