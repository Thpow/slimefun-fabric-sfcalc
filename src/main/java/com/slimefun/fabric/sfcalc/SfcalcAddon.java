package com.slimefun.fabric.sfcalc;

import net.fabricmc.api.ModInitializer;

/** Entrypoint for the extracted SFCalc addon jar. */
public final class SfcalcAddon implements ModInitializer {
    @Override
    public void onInitialize() {
        SfcalcMechanics.register();
    }
}
