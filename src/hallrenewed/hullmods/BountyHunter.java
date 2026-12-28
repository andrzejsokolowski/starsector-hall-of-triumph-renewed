package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.ShipAPI;

/** Bounty Hunters: stronger against ships with an officer, AI cores included. */
public final class BountyHunter extends MoreDamage {

    public BountyHunter() {
        super("15%");
    }

    @Override
    float percent(ShipAPI ship, ShipAPI target) {
        return target.getCaptain() != null && !target.getCaptain().isDefault() ? 15f : 0f;
    }
}
