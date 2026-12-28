package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;

import java.util.HashSet;
import java.util.Set;

/** Armed Freighters: every missile weapon gets half its ammo again, once. */
public final class DeepMagazines extends HallHullMod {

    public DeepMagazines() {
        super("half");
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        Set<WeaponAPI> refilled = memory(ship, HashSet::new);
        for (WeaponAPI weapon : ship.getAllWeapons()) {
            if (weapon.getType() != WeaponType.MISSILE || !weapon.usesAmmo() || weapon.getMaxAmmo() <= 0
                    || weapon.getAmmo() > 0 || weapon.isInBurst() || weapon.isDecorative()) continue;
            // Rounded up, so a launcher with one missile gets one.
            if (refilled.add(weapon)) weapon.setAmmo((weapon.getMaxAmmo() + 1) / 2);
        }
    }
}
