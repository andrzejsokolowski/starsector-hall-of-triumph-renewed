package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.impl.combat.MineStrikeStats;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.util.vector.Vector2f;

/** Devils: a Doom mine behind the ship when it comes out of phase. */
public final class FallenStar extends HallHullMod {

    private static final float EVERY = 10f, FADE_IN = 0.5f;

    private static final class Phase {
        private boolean phased;
        private float wait;
    }

    public FallenStar() {
        super("10");
    }

    @Override
    public boolean isApplicableToShip(ShipAPI ship) {
        return isPhaseShip(ship);
    }

    @Override
    public String getUnapplicableReason(ShipAPI ship) {
        return "Can only be installed on phase ships";
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        Phase phase = memory(ship, Phase::new);
        // In the battle's time: a phased ship's own runs three times faster.
        phase.wait -= amount / Math.max(0.01f, ship.getMutableStats().getTimeMult().getModifiedValue());
        boolean out = phase.phased && !ship.isPhased();
        phase.phased = ship.isPhased();
        if (!out || phase.wait > 0f) return;
        phase.wait = EVERY;

        // Mines drift forward and hurt their own ship too, so this one starts outside its blast and faces away.
        float back = ship.getFacing() + 180f;
        Vector2f spot = Misc.getUnitVectorAtDegreeAngle(back);
        spot.scale(ship.getCollisionRadius() + 200f);
        Vector2f.add(spot, ship.getLocation(), spot);
        MissileAPI mine = (MissileAPI) engine.spawnProjectile(ship, null, "minelayer2", spot, back, null);
        engine.applyDamageModifiersToSpawnedProjectileWithNullWeapon(ship, WeaponType.MISSILE, false, mine.getDamage());
        mine.getVelocity().scale(0f);
        mine.fadeOutThenIn(FADE_IN);
        mine.setFlightTime(mine.getMaxFlightTime() - MineStrikeStats.LIVE_TIME);
        Global.getSoundPlayer().playSound("mine_teleport", 1f, 1f, mine.getLocation(), mine.getVelocity());
    }
}
