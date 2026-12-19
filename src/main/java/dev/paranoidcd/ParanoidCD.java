package dev.paranoidcd;

import dev.paranoidcd.config.Config;
import dev.paranoidcd.render.OverlayPipeline;
import net.fabricmc.api.ClientModInitializer;

public class ParanoidCD implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        OverlayPipeline.init();
    }
}
