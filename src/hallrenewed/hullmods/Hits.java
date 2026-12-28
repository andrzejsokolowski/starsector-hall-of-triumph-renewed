package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.combat.listeners.DamageListener;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Who last damaged whose hull in this battle, and who destroyed whom. */
final class Hits implements DamageListener {

    private static final String KEY = "htr_hits";

    static final class Hit {
        final ShipAPI by;
        final float time;

        private Hit(ShipAPI by, float time) {
            this.by = by;
            this.time = time;
        }
    }

    private final Map<ShipAPI, Hit> last = new HashMap<>();
    private final Map<ShipAPI, Integer> kills = new HashMap<>();
    private final Set<ShipAPI> dead = new HashSet<>();

    static Hits of(CombatEngineAPI engine) {
        Object found = engine.getCustomData().get(KEY);
        if (found == null) {
            found = new Hits();
            engine.getCustomData().put(KEY, found);
            engine.getListenerManager().addListener(found);
        }
        return (Hits) found;
    }

    @Override
    public void reportDamageApplied(Object source, CombatEntityAPI target, ApplyDamageResultAPI result) {
        if (!(target instanceof ShipAPI) || result.getDamageToHull() <= 0f) return;
        ShipAPI by = whole(shipOf(source)), hit = whole((ShipAPI) target);
        if (by == null || by.getOwner() == hit.getOwner()) return;
        last.put(hit, new Hit(by, Global.getCombatEngine().getTotalElapsedTime(false)));
    }

    /** The last enemy that damaged this ship's hull, or null. */
    Hit on(ShipAPI ship) {
        return last.get(whole(ship));
    }

    /** Ships, not fighters, whose last hull damage came from this ship or its fighters. */
    int kills(ShipAPI ship) {
        for (Map.Entry<ShipAPI, Hit> e : last.entrySet()) {
            ShipAPI other = e.getKey();
            if (other.isFighter() || !(other.isHulk() || other.getHitpoints() <= 0f) || !dead.add(other)) continue;
            kills.merge(e.getValue().by, 1, Integer::sum);
        }
        return kills.getOrDefault(whole(ship), 0);
    }

    private static ShipAPI shipOf(Object source) {
        if (source instanceof ShipAPI) return (ShipAPI) source;
        if (source instanceof DamagingProjectileAPI) return ((DamagingProjectileAPI) source).getSource();
        if (source instanceof BeamAPI) return ((BeamAPI) source).getSource();
        if (source instanceof WeaponAPI) return ((WeaponAPI) source).getShip();
        return null;
    }

    /** The carrier for a fighter, the ship itself for one of its modules. */
    static ShipAPI whole(ShipAPI ship) {
        if (ship == null) return null;
        if (ship.isFighter() && ship.getWing() != null && ship.getWing().getSourceShip() != null) ship = ship.getWing().getSourceShip();
        return ship.getParentStation() != null ? ship.getParentStation() : ship;
    }
}
