package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.impl.combat.MoteAIScript;
import com.fs.starfarer.api.impl.combat.MoteControlScript;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.util.vector.Vector2f;

import java.util.ArrayList;
import java.util.List;

/** Secret Projects: the Ziggurat's motes, a few of them, on any ship. */
public final class LooseMotes extends HallHullMod {

    private static final float EVERY = 8f;

    private static final class Swarm {
        private final List<MissileAPI> motes = new ArrayList<>();
        private float wait = 1f;
    }

    public LooseMotes() {
        super("8", "3", "4", "5", "6");
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        Swarm swarm = memory(ship, Swarm::new);
        MoteControlScript.SharedMoteAIData shared = MoteControlScript.getSharedData(ship);
        // On the Ziggurat its own system does this.
        if (ship.getSystem() == null || !"mote_control".equals(ship.getSystem().getId())) {
            shared.elapsed += amount;
            shared.motes.removeIf(mote -> !engine.isMissileAlive(mote));
        }
        swarm.motes.removeIf(mote -> !engine.isMissileAlive(mote));
        swarm.wait -= amount;
        if (swarm.wait > 0f || ship.isPhased() || ship.getFluxTracker().isOverloadedOrVenting()
                || swarm.motes.size() >= bySize(ship, 3, 4, 5, 6)) return;
        swarm.wait = EVERY;

        float angle = (float) Math.random() * 360f;
        Vector2f from = Misc.getUnitVectorAtDegreeAngle(angle);
        from.scale(ship.getCollisionRadius() * 0.5f);
        Vector2f.add(from, ship.getLocation(), from);
        String launcher = MoteControlScript.getWeaponId(ship);
        MissileAPI mote = (MissileAPI) engine.spawnProjectile(ship, null, launcher, from, angle, null);
        mote.setWeaponSpec(launcher);
        mote.setMissileAI(new MoteAIScript(mote));
        mote.getActiveLayers().remove(CombatEngineLayers.FF_INDICATORS_LAYER);
        mote.setEmpResistance(10000);
        shared.motes.add(mote);
        swarm.motes.add(mote);
        Global.getSoundPlayer().playSound("mote_attractor_launch_mote", 1f, 0.25f, from, new Vector2f());
    }
}
