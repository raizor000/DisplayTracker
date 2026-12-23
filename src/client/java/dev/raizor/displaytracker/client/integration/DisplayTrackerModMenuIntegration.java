package dev.raizor.displaytracker.client.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.raizor.displaytracker.client.gui.DisplayTrackerConfigScreen;

public final class DisplayTrackerModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return DisplayTrackerConfigScreen::new;
    }
}
