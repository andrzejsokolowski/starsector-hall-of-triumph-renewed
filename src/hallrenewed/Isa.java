package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.FullName.Gender;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.CustomRepImpact;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.RepActionEnvelope;
import com.fs.starfarer.api.impl.campaign.CoreReputationPlugin.RepActions;
import com.fs.starfarer.api.impl.campaign.ids.Factions;

import java.util.Map;

/** The Hall's curator. One person per save, in the comm directory of the colony with the Hall. */
public final class Isa {

    private static final String KEY = "htr_isa";
    static final String FLAG = "$htr_isa";
    private static final String CURATOR = "htr_curator";

    private Isa() {
    }

    public static PersonAPI get() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object saved = data.get(KEY);
        if (saved instanceof PersonAPI) return (PersonAPI) saved;
        PersonAPI isa = Global.getSector().getFaction(Factions.PLAYER).createRandomPerson(Gender.FEMALE);
        isa.setName(new FullName("Isa", "", Gender.FEMALE));
        isa.setPortraitSprite("graphics/portraits/portrait27.png");
        isa.setRankId(CURATOR);
        isa.setPostId(CURATOR);
        isa.getMemoryWithoutUpdate().set(FLAG, true);
        data.put(KEY, isa);
        return isa;
    }

    /** Called by the Hall all the time, so she follows it to wherever it stands. */
    static void workAt(MarketAPI market) {
        PersonAPI isa = get();
        if (isa.getMarket() != market) {
            if (isa.getMarket() != null) {
                // Two Halls, after taking a colony that has one: she stays where she is.
                if (isa.getMarket().isPlayerOwned() && isa.getMarket().hasIndustry(HallOfTriumph.ID)) return;
                leave(isa.getMarket());
            }
            market.addPerson(isa);
            isa.setMarket(market);
        }
        if (market.getCommDirectory().getEntryForPerson(isa) == null) market.getCommDirectory().addPerson(isa);
    }

    static void leave(MarketAPI market) {
        PersonAPI isa = get();
        if (isa.getMarket() != market) return;
        market.getCommDirectory().removePerson(isa);
        market.removePerson(isa);
        isa.setMarket(null);
    }

    /** Relationship points, -100 to 100. */
    public static int relationship() {
        return Math.round(get().getRelToPlayer().getRel() * 100f);
    }

    /** Changes the relationship and says so in the dialog. Returns the points it really changed by. */
    static int changeRelationship(int points, TextPanelAPI text) {
        int before = relationship();
        CustomRepImpact impact = new CustomRepImpact();
        impact.delta = points / 100f;
        Global.getSector().adjustPlayerReputation(new RepActionEnvelope(RepActions.CUSTOM, impact, null, text, true), get());
        return relationship() - before;
    }
}
