package hallrenewed;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;

public class HallModPlugin extends BaseModPlugin {

    @Override
    public void onApplicationLoad() {
        HallItemEffect.install();
    }

    /** Again here: another mod may have replaced an item's effect after this one loaded. */
    @Override
    public void onGameLoad(boolean newGame) {
        HallItemEffect.install();
        Global.getSector().getListenerManager().addListener(new MuseumOption(), true);
        // For ships donated before the sets existed, or before a set lost a mod.
        for (ShipSets.ShipSet set : ShipSets.unlock()) {
            Global.getSector().getCampaignUI().addMessage("Hall of Triumph set complete: " + set.name + ". New hullmod: "
                    + set.hullmod.getDisplayName());
        }
    }
}
