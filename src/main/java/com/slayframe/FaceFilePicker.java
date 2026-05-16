package com.slayframe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

public final class FaceFilePicker {

    private static final Logger LOG = LoggerFactory.getLogger("slayframe");

    public enum Target {
        FACE,
        GAP
    }

    private static final String[] EXTENSIONS = {".png", ".jpg", ".jpeg", ".gif", ".bmp", ".webp"};

    private FaceFilePicker() {}

    public static void open(MoggedMenuScreen screen, Target target) {
        MoggedConfig.load();
        screen.setStatus(Text.literal("§7Opening file explorer..."));

        Thread picker = new Thread(() -> {
            try {
                Path selected = pickImageFile();
                if (selected == null) {
                    runOnClient(() -> screen.setStatus(Text.literal("§7Cancelled — no file chosen")));
                    return;
                }

                String fileName = selected.getFileName().toString();
                runOnClient(() -> screen.setStatus(Text.literal("§7Saving §f" + fileName + "§7...")));

                if (target == Target.FACE) {
                    saveFaceImage(selected);
                    runOnClient(() -> {
                        FaceTextureManager.reloadSafe();
                        screen.setSelectedFaceName(fileName);
                        screen.setStatus(Text.literal("§aFace selected: §f" + fileName));
                        screen.rebuild();
                    });
                } else {
                    saveGapImage(selected);
                    runOnClient(() -> {
                        MoggedConfig.get().customGapEnabled = true;
                        MoggedConfig.save();
                        GapPackManager.scheduleApply();
                        FaceTextureManager.reloadGapSafe();
                        screen.setSelectedGapName(fileName);
                        screen.setStatus(Text.literal("§aGap selected: §f" + fileName));
                        screen.rebuild();
                    });
                }
            } catch (Exception e) {
                LOG.error("Image picker failed", e);
                String msg = describeError(e);
                runOnClient(() -> screen.setStatus(Text.literal("§c" + msg)));
            }
        }, "SlayFrame-ImagePicker");
        picker.setDaemon(true);
        picker.start();
    }

    private static void saveFaceImage(Path selected) throws Exception {
        Path target = MoggedConfig.get().facePath();
        Files.createDirectories(target.getParent());
        String name = selected.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) {
            Files.copy(selected, target, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        BufferedImage image = ImageUtil.readImage(selected);
        ImageUtil.writePng(image, target);
        image.flush();
    }

    private static void saveGapImage(Path selected) throws Exception {
        Path target = MoggedConfig.get().gapPath();
        Files.createDirectories(target.getParent());
        BufferedImage image = ImageUtil.readImage(selected);
        ImageUtil.writePng(image, target);
        image.flush();
    }

    /** Windows: PowerShell dialog first (works best with Minecraft). Others: AWT. */
    private static Path pickImageFile() throws Exception {
        if (isWindows()) {
            try {
                Path picked = pickWithPowerShell();
                if (picked != null) {
                    return picked;
                }
            } catch (Exception psError) {
                LOG.warn("PowerShell picker failed, trying AWT", psError);
            }
        }

        try {
            return pickWithAwtDialog();
        } catch (Exception awtError) {
            if (isWindows()) {
                throw new Exception("Could not open file explorer. Try moving the game window and click the button again.", awtError);
            }
            throw awtError;
        }
    }

    private static Path pickWithAwtDialog() throws Exception {
        AtomicReference<Path> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();

        System.setProperty("java.awt.headless", "false");

        Runnable pick = () -> {
            try {
                result.set(openAwtFileDialog());
            } catch (Exception e) {
                error.set(e);
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            pick.run();
        } else {
            SwingUtilities.invokeAndWait(pick);
        }

        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static Path openAwtFileDialog() throws Exception {
        Path start = MoggedConfig.configDir();
        Frame frame = new Frame();
        frame.setUndecorated(true);
        frame.setAlwaysOnTop(true);
        try {
            FileDialog dialog = new FileDialog(frame, "Choose image — SlayFrame", FileDialog.LOAD);
            dialog.setFilenameFilter((dir, name) -> hasImageExtension(name));
            if (Files.isDirectory(start)) {
                dialog.setDirectory(start.toAbsolutePath().toString());
            }
            dialog.setLocationRelativeTo(null);
            dialog.setVisible(true);

            String file = dialog.getFile();
            String directory = dialog.getDirectory();
            if (file == null || directory == null) {
                return null;
            }
            return Path.of(directory, file);
        } finally {
            frame.dispose();
        }
    }

    private static Path pickWithPowerShell() throws Exception {
        Path start = MoggedConfig.configDir();
        String startDir = Files.isDirectory(start) ? start.toAbsolutePath().toString() : System.getProperty("user.home");
        String escapedDir = startDir.replace("'", "''");

        String script = """
                Add-Type -AssemblyName System.Windows.Forms
                $d = New-Object System.Windows.Forms.OpenFileDialog
                $d.Filter = 'Images (*.png;*.jpg;*.jpeg;*.gif;*.bmp;*.webp)|*.png;*.jpg;*.jpeg;*.gif;*.bmp;*.webp|All files (*.*)|*.*'
                $d.Title = 'Choose image — SlayFrame'
                $d.InitialDirectory = '%s'
                if ($d.ShowDialog() -eq 'OK') { Write-Output $d.FileName }
                """.formatted(escapedDir);

        Process process = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-STA",
                "-Command",
                script
        ).redirectErrorStream(true).start();

        String output = new String(process.getInputStream().readAllBytes()).trim();
        int code = process.waitFor();
        if (code != 0 || output.isEmpty()) {
            return null;
        }
        Path path = Path.of(output);
        return Files.isRegularFile(path) ? path : null;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static boolean hasImageExtension(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : EXTENSIONS) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private static String describeError(Exception e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = e.getClass().getSimpleName();
        }
        if (e.getCause() != null && e.getCause().getMessage() != null) {
            msg = msg + " (" + e.getCause().getMessage() + ")";
        }
        return "Error: " + msg;
    }

    private static void runOnClient(Runnable action) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(action);
        }
    }
}
