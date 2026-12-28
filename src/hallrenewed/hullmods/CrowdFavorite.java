package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

/** Arena Champions: stronger with every ship it destroys. */
public final class CrowdFavorite extends MoreDamage {

    private static final int EACH = 3, MOST = 15;

    public CrowdFavorite() {
        super("3%", "15%");
    }

    @Override
    float percent(ShipAPI ship, ShipAPI target) {
        return Math.min(MOST, EACH * Hits.of(Global.getCombatEngine()).kills(ship));
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        int percent = (int) percent(ship, null);
        if (percent > 0) status(engine, ship, "+" + percent + "% damage");
    }
}
