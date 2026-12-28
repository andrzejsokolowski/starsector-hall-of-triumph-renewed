package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.combat.listeners.DamageListener;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;

/** Gods of War: the shield answers with lightning. */
public final class StormShield extends HallHullMod {

    private static final float PER_BOLT = 1000f, RANGE = 800f, DAMAGE = 200f;
    private static final Color FRINGE = new Color(90, 150, 255, 255), CORE = new Color(235, 245, 255, 255);

    /** Damage the shield took that has not been answered yet. */
    private static final class Charge implements DamageListener {
        private float stored;

        @Override
        public void reportDamageApplied(Object source, CombatEntityAPI target, ApplyDamageResultAPI result) {
            stored += Math.max(0f, result.getDamageToShields());
        }
    }

    public StormShield() {
        super("1,000", "800", "200");
    }

    @Override
    public boolean isApplicableToShip(ShipAPI ship) {
        return ship != null && ship.getShield() != null && ship.getShield().getType() != ShieldType.NONE;
    }

    @Override
    public String getUnapplicableReason(ShipAPI ship) {
        return "Ship has no shields";
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        Charge charge = memory(ship, () -> {
            Charge fresh = new Charge();
            ship.addListener(fresh);
            return fresh;
        });
        if (charge.stored < PER_BOLT) return;
        ShipAPI target = closest(engine, ship);
        // One bolt can wait for a target, not a whole battle's worth.
        if (target == null) {
            charge.stored = PER_BOLT;
            return;
        }
        charge.stored -= PER_BOLT;
        Vector2f from = Misc.getUnitVectorAtDegreeAngle(Misc.getAngleInDegrees(ship.getLocation(), target.getLocation()));
        from.scale(ship.getShield() == null ? ship.getCollisionRadius() : ship.getShield().getRadius());
        Vector2f.add(from, ship.getLocation(), from);
        engine.spawnEmpArc(ship, from, ship, target, DamageType.ENERGY, DAMAGE, 0f, 100000f, "tachyon_lance_emp_impact", 25f, FRINGE, CORE);
    }

    private static ShipAPI closest(CombatEngineAPI engine, ShipAPI ship) {
        ShipAPI best = null;
        float near = RANGE;
        for (ShipAPI other : engine.getShips()) {
            if (other.getOwner() == ship.getOwner() || other.getOwner() == 100 || !other.isAlive() || other.isPhased() || !other.isTargetable()) continue;
            float gap = Misc.getDistance(ship.getLocation(), other.getLocation()) - ship.getCollisionRadius() - other.getCollisionRadius();
            if (gap >= near) continue;
            near = gap;
            best = other;
        }
        return best;
    }
}
