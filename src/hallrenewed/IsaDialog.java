package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetMemberPickerListener;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.FireAll;
import com.fs.starfarer.api.impl.campaign.rulecmd.SetStoryOption;
import com.fs.starfarer.api.impl.campaign.rulecmd.SetStoryOption.BaseOptionStoryPointActionDelegate;
import com.fs.starfarer.api.impl.campaign.rulecmd.SetStoryOption.StoryOptionParams;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Talking to Isa: the museum, donating a ship and taking one back. Option ids are the ones in rules.csv. */
public final class IsaDialog {

    static final int FREE_RELATIONSHIP = 75;
    static final int STORY_POINTS = 2;

    private static final String MUSEUM = "htr_museum";
    private static final String DONATE = "htr_donate";
    private static final String DONATE_CONFIRM = "htr_donateConfirm";
    private static final String TAKE = "htr_take";
    private static final String TAKE_CONFIRM = "htr_takeConfirm";
    private static final String BACK = "htr_back";
    private static final String PICKED = "$htr_picked";

    private final InteractionDialogAPI dialog;
    private final Map<String, MemoryAPI> memoryMap;
    private final OptionPanelAPI options;
    private final TextPanelAPI text;
    private final CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();

    public IsaDialog(InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        this.dialog = dialog;
        this.memoryMap = memoryMap;
        this.options = dialog.getOptionPanel();
        this.text = dialog.getTextPanel();
    }

    public void run(String step) {
        switch (step) {
            case "options":
                addOptions();
                break;
            case "museum":
                // Her options again first: picking one clears them, and they must be there when the museum closes.
                main();
                Museum museum = new Museum();
                dialog.showCustomDialog(museum.width(), museum.height(), museum);
                break;
            case "donate":
                pick("Donate a ship", "Select", donatable(), this::askDonate);
                break;
            case "donateConfirm":
                donate(find(donatable()));
                break;
            case "take":
                pick("Take a ship back", "Select", new ArrayList<>(Exhibits.all()), this::askTake);
                break;
            case "takeConfirm":
                take(find(Exhibits.all()));
                break;
            default:
                main();
        }
    }

    // First page.

    private void addOptions() {
        // Not ShowPersonVisual: that hides the relationship bar for the player's own people.
        dialog.getVisualPanel().showPersonInfo(Isa.get(), true, true);
        options.addOption("View the museum", MUSEUM);
        List<FleetMemberAPI> unique = uniqueInFleet();
        if (!unique.isEmpty()) {
            options.addOption("Donate a ship", DONATE);
            if (donatable().isEmpty()) {
                options.setEnabled(DONATE, false);
                StringBuilder why = new StringBuilder();
                for (FleetMemberAPI ship : unique) {
                    if (why.length() > 0) why.append("\n");
                    why.append(ship.getShipName()).append(": ").append(whyNot(ship));
                }
                options.setTooltip(DONATE, why.toString());
            }
        }
        if (Exhibits.count() > 0) {
            options.addOption("Take a ship back", TAKE);
            options.setTooltip(TAKE, "Free at relationship " + FREE_RELATIONSHIP + " or more. Below that, "
                    + STORY_POINTS + " " + Misc.STORY + " points.");
            options.setTooltipHighlights(TAKE, "" + FREE_RELATIONSHIP, STORY_POINTS + " " + Misc.STORY + " points");
            options.setTooltipHighlightColors(TAKE, Misc.getHighlightColor(), Misc.getStoryOptionColor());
        }
    }

    private void main() {
        options.clearOptions();
        FireAll.fire(null, dialog, memoryMap, "PopulateOptions");
    }

    private void pick(String title, String ok, List<FleetMemberAPI> ships, Consumer<FleetMemberAPI> next) {
        if (ships.isEmpty()) {
            main();
            return;
        }
        dialog.showFleetMemberPickerDialog(title, ok, "Cancel", 3, 7, 58f, true, false, ships, new FleetMemberPickerListener() {
            @Override
            public void pickedFleetMembers(List<FleetMemberAPI> picked) {
                if (picked == null || picked.isEmpty()) {
                    main();
                    return;
                }
                FleetMemberAPI ship = picked.get(0);
                Isa.get().getMemoryWithoutUpdate().set(PICKED, ship.getId(), 0f);
                dialog.getVisualPanel().showFleetMemberInfo(ship);
                options.clearOptions();
                next.accept(ship);
                options.addOption("Never mind", BACK);
                options.setShortcut(BACK, Keyboard.KEY_ESCAPE, false, false, false, true);
            }

            @Override
            public void cancelledFleetMemberPicking() {
                main();
            }
        });
    }

    private static FleetMemberAPI find(List<FleetMemberAPI> ships) {
        String id = Isa.get().getMemoryWithoutUpdate().getString(PICKED);
        for (FleetMemberAPI ship : ships) if (ship.getId().equals(id)) return ship;
        return null;
    }

    private static String name(FleetMemberAPI ship) {
        return ship.getShipName() + " (" + ship.getHullSpec().getHullNameWithDashClass() + ")";
    }

    // Donating.

    private List<FleetMemberAPI> uniqueInFleet() {
        List<FleetMemberAPI> found = new ArrayList<>();
        for (FleetMemberAPI ship : fleet.getFleetData().getMembersListCopy()) {
            if (!ship.isFighterWing() && UniqueShips.idOf(ship.getHullSpec()) != null) found.add(ship);
        }
        return found;
    }

    private List<FleetMemberAPI> donatable() {
        List<FleetMemberAPI> found = uniqueInFleet();
        found.removeIf(ship -> whyNot(ship) != null);
        return found;
    }

    private static String whyNot(FleetMemberAPI ship) {
        if (Exhibits.has(ship.getHullSpec())) return "the Hall already has one";
        if (ship.isFlagship()) return "you are flying it";
        if (Fittings.captainMustStay(ship)) return "its captain can't leave it";
        return null;
    }

    private void askDonate(FleetMemberAPI ship) {
        text.addPara("Donate the " + name(ship) + "?");
        text.addPara("Relationship with Isa: %s", Misc.getHighlightColor(), "+" + Math.min(Exhibits.gift(ship), 100 - Isa.relationship()));
        text.addPara("Credits a month: %s", Misc.getHighlightColor(), "+" + Misc.getWithDGS(Exhibits.credits(ship)));
        ShipSets.ShipSet set = ShipSets.of(UniqueShips.idOf(ship.getHullSpec()));
        if (set != null) {
            text.addPara("Set: %s", Misc.getHighlightColor(), set.name + ", " + set.shown(ShipSets.onDisplay()) + " of " + set.size() + " on display");
            if (set.hullmod != null && !set.unlocked()) {
                text.addPara("Hullmod: %s", Misc.getHighlightColor(), set.hullmod.getDisplayName() + ", needs " + set.needed());
            }
        }
        text.addPara("You keep its weapons, fighters and officer.");
        options.addOption("Donate it", DONATE_CONFIRM);
    }

    private void donate(FleetMemberAPI ship) {
        if (ship != null) {
            String captain = Fittings.freeCaptain(ship, fleet);
            String kept = Fittings.strip(ship, fleet.getCargo());
            fleet.getFleetData().removeFleetMember(ship);
            text.addPara("The " + ship.getShipName() + " is now in the Hall.");
            if (kept != null) text.addPara("Its " + kept + " are in your cargo.");
            if (captain != null) text.addPara(captain);
            Exhibits.add(ship, Isa.changeRelationship(Exhibits.gift(ship), text));
            for (ShipSets.ShipSet set : ShipSets.unlock()) {
                text.addPara("New hullmod: %s", Misc.getHighlightColor(), set.hullmod.getDisplayName());
                Global.getSoundPlayer().playUISound("ui_acquired_hullmod", 1f, 1f);
            }
            refreshHall();
        }
        main();
    }

    // Taking back.

    private void askTake(FleetMemberAPI ship) {
        text.addPara("Take back the " + name(ship) + "?");
        text.addPara("Relationship with Isa: %s", Misc.getNegativeHighlightColor(), "-" + Exhibits.giftOf(ship));
        options.addOption("Take it back", TAKE_CONFIRM);
        if (Isa.relationship() >= FREE_RELATIONSHIP) return;
        StoryOptionParams params = new StoryOptionParams(TAKE_CONFIRM, STORY_POINTS, "htrTakeShipBack", "general",
                "Took the " + name(ship) + " back from the Hall of Triumph");
        SetStoryOption.set(dialog, params, new BaseOptionStoryPointActionDelegate(dialog, params));
    }

    private void take(FleetMemberAPI ship) {
        if (ship != null) {
            int gift = Exhibits.remove(ship);
            fleet.getFleetData().addFleetMember(ship);
            text.addPara("The " + ship.getShipName() + " is back in your fleet.");
            Isa.changeRelationship(-gift, text);
            refreshHall();
        }
        main();
    }

    /** So the colony screen shows the new income at once. */
    private static void refreshHall() {
        if (Isa.get().getMarket() != null) Isa.get().getMarket().reapplyIndustries();
    }
}
