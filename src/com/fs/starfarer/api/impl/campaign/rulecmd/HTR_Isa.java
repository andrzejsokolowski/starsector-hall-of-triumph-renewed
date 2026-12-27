package com.fs.starfarer.api.impl.campaign.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import hallrenewed.IsaDialog;

import java.util.List;
import java.util.Map;

/** Called from rules.csv while talking to Isa. The game looks for rule commands in this package. */
public class HTR_Isa extends BaseCommandPlugin {

    @Override
    public boolean doesCommandAddOptions() {
        return true;
    }

    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        new IsaDialog(dialog, memoryMap).run(params.get(0).getString(memoryMap));
        return true;
    }
}
