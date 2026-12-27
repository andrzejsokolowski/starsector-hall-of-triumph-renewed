package hallrenewed;

import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.listeners.BaseIndustryOptionProvider;
import com.fs.starfarer.api.campaign.listeners.DialogCreatorUI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;

import java.util.Collections;
import java.util.List;

/** "View the museum" in the menu of the Hall on the colony screen. */
final class MuseumOption extends BaseIndustryOptionProvider {

    private static final Object VIEW = new Object();

    @Override
    public List<IndustryOptionData> getIndustryOptions(Industry industry) {
        if (isUnsuitable(industry, false) || !(industry instanceof HallOfTriumph) || !industry.getMarket().isPlayerOwned()) return null;
        return Collections.singletonList(new IndustryOptionData("View the museum...", VIEW, industry, this));
    }

    @Override
    public void createTooltip(IndustryOptionData option, TooltipMakerAPI tooltip, float width) {
        tooltip.addPara("See the ships on display.", 0f);
    }

    @Override
    public void optionSelected(IndustryOptionData option, DialogCreatorUI ui) {
        if (option.id != VIEW) return;
        Museum museum = new Museum();
        ui.showDialog(museum.width(), museum.height(), museum);
    }
}
