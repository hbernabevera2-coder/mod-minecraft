package com.slayframe;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class SlayFrameClient implements ClientModInitializer {

    public static final String BUILD_ID = "1.21.11-drawTexture";

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    private static int deferFaceLoad = 40;

    @Override
    public void onInitializeClient() {
        KillOverlayManager.init();
        MoggedMenuKeybinds.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (deferFaceLoad > 0) {
                deferFaceLoad--;
                if (deferFaceLoad == 0 && client.getWindow() != null) {
                    MoggedConfig.load();
                    FaceTextureManager.reloadSafe();
                    if (MoggedConfig.get().customGapEnabled) {
                        GapPackManager.scheduleApply();
                    }
                    LOG.info("SlayFrame textures loaded");
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerMoggedCommands(dispatcher, "mogged");
            registerMoggedCommands(dispatcher, "slayframe");
        });

        String mc = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
        LOG.info("SlayFrame 1.3.0 [{}] — Minecraft {} — tecla M", BUILD_ID, mc);
    }

    private static void registerMoggedCommands(CommandDispatcher<FabricClientCommandSource> dispatcher, String name) {
        dispatcher.register(literal(name)
                .executes(ctx -> openMenu(ctx))
                .then(literal("menu").executes(ctx -> openMenu(ctx)))
                .then(literal("reload").executes(ctx -> {
                    MoggedConfig.load();
                    FaceTextureManager.reloadSafe();
                    FaceTextureManager.reloadGapSafe();
                    GapPackManager.scheduleApply();
                    ctx.getSource().sendFeedback(Text.literal("§a[SlayFrame] Reloaded"));
                    return 1;
                }))
                .then(literal("preview").executes(ctx -> {
                    MoggedConfig.load();
                    FaceTextureManager.reloadSafe();
                    KillOverlayManager.previewOverlay();
                    ctx.getSource().sendFeedback(Text.literal("§a[SlayFrame] Kill overlay preview"));
                    return 1;
                })));
    }

    private static int openMenu(com.mojang.brigadier.context.CommandContext<FabricClientCommandSource> ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.setScreen(new MoggedMenuScreen(client.currentScreen)));
        ctx.getSource().sendFeedback(Text.literal("§a[SlayFrame] Menu opened"));
        return 1;
    }

    public static void openMenuScreen() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        client.execute(() -> {
            if (client.currentScreen instanceof MoggedMenuScreen) {
                return;
            }
            client.setScreen(new MoggedMenuScreen(client.currentScreen));
        });
    }
}
