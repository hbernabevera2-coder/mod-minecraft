package com.slayframe;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class SlayFrameClient implements ClientModInitializer {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");
    private static int deferFaceLoad = 80;

    @Override
    public void onInitializeClient() {
        try {
            KillOverlayManager.init();
            MoggedMenuKeybinds.register();
        } catch (Throwable t) {
            LOG.error("Init failed", t);
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (deferFaceLoad > 0) {
                deferFaceLoad--;
                if (deferFaceLoad == 0 && client.getWindow() != null) {
                    MoggedConfig.load();
                    FaceTextureManager.scheduleReload();
                    if (MoggedConfig.get().customGapEnabled) {
                        GapPackManager.scheduleApply();
                    }
                    LOG.info("SlayFrame ready");
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerMoggedCommands(dispatcher, "mogged");
            registerMoggedCommands(dispatcher, "slayframe");
        });

        LOG.info("SlayFrame OK - Mods | tecla M | /slayframe menu");
    }

    private static void registerMoggedCommands(CommandDispatcher<FabricClientCommandSource> dispatcher, String name) {
        dispatcher.register(literal(name)
                .executes(ctx -> openMenu(ctx))
                .then(literal("menu").executes(ctx -> openMenu(ctx)))
                .then(literal("reload").executes(ctx -> {
                    MoggedConfig.load();
                    FaceTextureManager.scheduleReload();
                    GapPackManager.scheduleApply();
                    ctx.getSource().sendFeedback(Text.literal("§a[SlayFrame] Reloaded"));
                    return 1;
                })));
    }

    private static int openMenu(com.mojang.brigadier.context.CommandContext<FabricClientCommandSource> ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.setScreen(new MoggedMenuScreen()));
        ctx.getSource().sendFeedback(Text.literal("§a[SlayFrame] Menu opened"));
        return 1;
    }

    public static void openMenuScreen() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(() -> client.setScreen(new MoggedMenuScreen()));
        }
    }
}
