package hallrenewed;

import com.fs.starfarer.api.BaseModPlugin;

public class HallModPlugin extends BaseModPlugin {

    @Override
    public void onApplicationLoad() {
        HallItemEffect.install();
    }

    /** Again here: another mod may have replaced an item's effect after this one loaded. */
    @Override
    public void onGameLoad(boolean newGame) {
        HallItemEffect.install();
    }
}
