package com.zombietakeover.client.dev;

import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Dev only, never active in normal play: with {@code -Dzombietakeover.shots=<script>} the client plays a script of
 * scenes in a singleplayer world and saves screenshots, so the look of things can be checked without a person at the
 * screen. Script lines: {@code cmd <command>} (run by the integrated server), {@code camera first|back|front},
 * {@code gui on|off}, {@code use on|off} (hold right-click), {@code attack on|off} (hold left-click), {@code reload} (press R), {@code useclick} (one right-click), {@code wait <ticks>}, {@code screen team|level2|none} (the pick-a-side screen), {@code shot <name>}, {@code quit}.
 */
public final class ShotDirector {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Deque<String> SCRIPT = new ArrayDeque<>();
    private static boolean loaded;
    private static int waitTicks = 60;
    /** A script step opened the pick-a-side screen: leave it up for the screenshot. */
    private static boolean keepScreen;

    private ShotDirector() {}

    public static boolean enabled() { return System.getProperty("zombietakeover.shots") != null; }

    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!loaded) {
            loaded = true;
            try {
                for (String line : Files.readAllLines(Path.of(System.getProperty("zombietakeover.shots")))) {
                    if (!line.isBlank() && !line.startsWith("#")) SCRIPT.add(line.trim());
                }
            } catch (Exception e) {
                LOG.error("SHOTS cannot read script", e);
                SCRIPT.add("quit");
            }
            LOG.info("SHOTS script with {} steps", SCRIPT.size());
        }
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)
                && !(keepScreen && mc.screen instanceof com.zombietakeover.client.TeamSelectScreen)) mc.setScreen(null);
        if (waitTicks > 0) { waitTicks--; return; }
        while (!SCRIPT.isEmpty() && waitTicks == 0) {
            String line = SCRIPT.poll();
            String arg = line.contains(" ") ? line.substring(line.indexOf(' ') + 1) : "";
            switch (line.split(" ")[0]) {
                case "cmd" -> {
                    MinecraftServer server = mc.getSingleplayerServer();
                    if (server != null) server.execute(() -> server.getCommands().performPrefixedCommand(
                            server.createCommandSourceStack().withSuppressedOutput(), arg));
                }
                case "camera" -> mc.options.setCameraType(switch (arg) {
                    case "back" -> CameraType.THIRD_PERSON_BACK;
                    case "front" -> CameraType.THIRD_PERSON_FRONT;
                    default -> CameraType.FIRST_PERSON;
                });
                case "gui" -> mc.options.hideGui = arg.equals("off");
                case "use" -> mc.options.keyUse.setDown(arg.equals("on"));
                case "attack" -> mc.options.keyAttack.setDown(arg.equals("on"));
                case "useclick" -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
                case "reload" -> net.minecraft.client.KeyMapping.click(com.zombietakeover.client.ClientModEvents.RELOAD.getKey());
                case "wait" -> waitTicks = Integer.parseInt(arg);
                case "screen" -> {
                    keepScreen = !arg.equals("none");
                    mc.setScreen(keepScreen ? new com.zombietakeover.client.TeamSelectScreen(arg.equals("level2")) : null);
                }
                case "shot" -> {
                    Screenshot.grab(mc.gameDirectory, arg + ".png", mc.getMainRenderTarget(), msg -> {});
                    LOG.info("SHOTS saved {}", arg);
                }
                case "quit" -> {
                    LOG.info("SHOTS done");
                    mc.stop();
                }
                default -> LOG.warn("SHOTS unknown step {}", line);
            }
        }
    }
}
