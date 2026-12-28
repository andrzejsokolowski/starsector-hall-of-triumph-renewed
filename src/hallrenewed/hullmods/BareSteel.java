package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

/** Onslaughts: tougher armor while the shield is down. */
public final class BareSteel extends HallHullMod {

    public BareSteel() {
        super("20%");
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        String id = spec.getId();
        if (ship.getShield() == null || ship.getShield().isOff()) {
            ship.getMutableStats().getArmorDamageTakenMult().modifyMult(id, 0.8f);
        } else {
            ship.getMutableStats().getArmorDamageTakenMult().unmodify(id);
        }
    }
}
