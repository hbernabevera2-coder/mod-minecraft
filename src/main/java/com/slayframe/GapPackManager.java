package com.slayframe;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

/** High-resolution golden apple resource pack (256px item textures). */
public final class GapPackManager {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    private static final String PACK_PROFILE_ID = "file/slayframe_gap";
    /** 256px = sharp in hand/HUD; Minecraft scales down cleanly (no 16px pixel soup). */
    private static final int GAP_TEX_SIZE = 256;

    private GapPackManager() {}

    public static Path packDir() {
        return FabricLoader.getInstance().getGameDir()
                .resolve("resourcepacks")
                .resolve("slayframe_gap");
    }

    public static void scheduleApply() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(GapPackManager::applyFromConfig);
        }
    }

    public static void applyFromConfig() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }

        try {
            if (!MoggedConfig.get().customGapEnabled) {
                disable(client);
                return;
            }

            Path gapSource = MoggedConfig.get().gapPath();
            if (!Files.isRegularFile(gapSource)) {
                LOG.warn("Custom gap enabled but {} is missing", gapSource);
                disable(client);
                return;
            }

            buildPack(gapSource);
            var manager = client.getResourcePackManager();
            manager.scanPacks();
            if (!manager.getIds().contains(PACK_PROFILE_ID)) {
                LOG.warn("Gap pack not found after scan: {}", PACK_PROFILE_ID);
                return;
            }
            manager.enable(PACK_PROFILE_ID);
            client.reloadResources();
            LOG.info("HD gap pack enabled ({}px)", GAP_TEX_SIZE);
        } catch (Exception e) {
            LOG.error("Failed to apply gap pack", e);
        }
    }

    public static void disable(MinecraftClient client) {
        try {
            var manager = client.getResourcePackManager();
            if (manager.getIds().contains(PACK_PROFILE_ID) && manager.getEnabledIds().contains(PACK_PROFILE_ID)) {
                manager.disable(PACK_PROFILE_ID);
                client.reloadResources();
            }
        } catch (Exception e) {
            LOG.error("Failed to disable gap pack", e);
        }
    }

    private static void buildPack(Path gapSource) throws Exception {
        Path root = packDir();
        Path itemDir = root.resolve("assets/minecraft/textures/item");
        Files.createDirectories(itemDir);

        Files.writeString(root.resolve("pack.mcmeta"), """
                {
                  "pack": {
                    "pack_format": 46,
                    "description": "SlayFrame HD Golden Apple"
                  }
                }
                """);

        BufferedImage image = ImageUtil.readImage(gapSource);
        BufferedImage icon = ImageUtil.applyCircularMask(ImageUtil.resizeSquareHQ(image, GAP_TEX_SIZE));
        image.flush();

        Path golden = itemDir.resolve("golden_apple.png");
        ImageUtil.writePng(icon, golden);
        Files.copy(golden, itemDir.resolve("enchanted_golden_apple.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        icon.flush();
    }
}
