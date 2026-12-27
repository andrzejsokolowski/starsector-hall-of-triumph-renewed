package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.util.Misc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;

/** Gives the player back what is on a ship before it goes to the Hall. Hull mods stay on it. */
final class Fittings {

    private Fittings() {
    }

    /** A captain who can't leave the ship and is not an AI core built into it. */
    static boolean captainMustStay(FleetMemberAPI ship) {
        PersonAPI captain = ship.getCaptain();
        return captain != null && !captain.isDefault() && Misc.isUnremovable(captain) && !captain.isAICore();
    }

    /** Weapons and fighters, from the ship and its modules, go to the cargo. Returns what there was, or null. */
    static String strip(FleetMemberAPI ship, CargoAPI cargo) {
        ShipVariantAPI bare = ship.getVariant().clone();
        bare.setSource(VariantSource.REFIT);
        Set<String> kept = new TreeSet<>(Comparator.reverseOrder());
        strip(bare, cargo, kept);
        ship.setVariant(bare, false, true);
        return kept.isEmpty() ? null : String.join(" and ", kept);
    }

    private static void strip(ShipVariantAPI variant, CargoAPI cargo, Set<String> kept) {
        for (String slot : new ArrayList<>(variant.getNonBuiltInWeaponSlots())) {
            String id = variant.getWeaponId(slot);
            if (id == null || id.isEmpty()) continue;
            cargo.addWeapons(id, 1);
            variant.clearSlot(slot);
            kept.add("weapons");
        }
        for (String id : new ArrayList<>(variant.getNonBuiltInWings())) {
            if (id == null || id.isEmpty()) continue;
            cargo.addFighters(id, 1);
            kept.add("fighters");
        }
        // Leaves built-in wings alone.
        for (int i = 0; i < variant.getWings().size(); i++) variant.setWingId(i, null);
        for (String slot : new ArrayList<>(variant.getModuleSlots())) {
            ShipVariantAPI module = variant.getModuleVariant(slot);
            if (module == null) continue;
            module = module.clone();
            module.setSource(VariantSource.REFIT);
            strip(module, cargo, kept);
            variant.setModuleVariant(slot, module);
        }
    }

    /**
     * Takes the captain off the ship: an officer stays in the fleet, an AI core goes to the cargo.
     * Returns a line saying so, or null when there was nobody. A core built into the ship stays on it.
     */
    static String freeCaptain(FleetMemberAPI ship, CampaignFleetAPI fleet) {
        PersonAPI captain = ship.getCaptain();
        if (captain == null || captain.isDefault() || Misc.isUnremovable(captain)) return null;
        ship.setCaptain(Global.getFactory().createPerson());
        if (captain.isAICore()) {
            fleet.getCargo().addCommodity(captain.getAICoreId(), 1);
            return "Its AI core is in your cargo.";
        }
        return captain.getNameString() + " can now command another ship.";
    }
}
