package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.listeners.DamageDealtModifier;
import org.lwjgl.util.vector.Vector2f;

/** A hullmod that makes the ship's hits on some targets stronger. */
abstract class MoreDamage extends HallHullMod {

    MoreDamage(String... numbers) {
        super(numbers);
    }

    /** Percent more damage from this ship to that one. A module's target is the ship it belongs to. */
    abstract float percent(ShipAPI ship, ShipAPI target);

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
        ship.addListener(new Dealt(ship));
    }

    private final class Dealt implements DamageDealtModifier {
        private final ShipAPI ship;

        private Dealt(ShipAPI ship) {
            this.ship = ship;
        }

        @Override
        public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
            if (!(target instanceof ShipAPI)) return null;
            float percent = percent(ship, Hits.whole((ShipAPI) target));
            if (percent <= 0f) return null;
            damage.getModifier().modifyPercent(spec.getId(), percent);
            return spec.getId();
        }
    }
}
