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
    }
}
