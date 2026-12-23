package dev.raizor.displaytracker.client.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.api.UpdateChannel;
import com.terraformersmc.modmenu.api.UpdateChecker;
import com.terraformersmc.modmenu.api.UpdateInfo;
import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.gui.DisplayTrackerConfigScreen;
import dev.raizor.displaytracker.client.i18n.Localization;
import dev.raizor.displaytracker.client.update.VersionChecker;
import net.minecraft.network.chat.Component;

public final class DisplayTrackerModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return DisplayTrackerConfigScreen::new;
    }

    @Override
    public UpdateChecker getUpdateChecker() {
        return () -> {
            if (!ModConfig.get().checkForUpdates) return null;
            VersionChecker.UpdateNotice notice = VersionChecker.checkForUpdate();
            if (notice == null) return null;
            return new UpdateInfo() {
                @Override
                public boolean isUpdateAvailable() {
                    return true;
                }

                @Override
                public Component getUpdateMessage() {
                    return Localization.text("update_available", notice.latestVersion());
                }

                @Override
                public String getDownloadLink() {
                    return notice.releaseUrl();
                }

                @Override
                public UpdateChannel getUpdateChannel() {
                    return UpdateChannel.RELEASE;
                }
            };
        };
    }
}
