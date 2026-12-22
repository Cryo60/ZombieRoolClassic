package me.cryo.zombieroolclassic;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Comparator;
import java.util.zip.ZipInputStream;

/** Installs each packaged world once per profile, preserving user saves and deletions. */
final class BundledWorlds {
    private static final String RESOURCES = "/zrc-worlds/";

    private BundledWorlds() {}

    static java.util.List<String> worldIds() {
        try (InputStream index = BundledWorlds.class.getResourceAsStream(RESOURCES + "index.txt")) {
            if (index == null) return java.util.List.of();
            return new String(index.readAllBytes(), StandardCharsets.US_ASCII).lines()
                    .filter(id -> id.matches("[a-z0-9_]+")).distinct().toList();
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Could not read the Classic map list", ex);
            return java.util.List.of();
        }
    }

    static void prepare(Path gameDirectory, String id) throws IOException {
        var saves = Files.createDirectories(gameDirectory.toAbsolutePath().normalize().resolve("saves"));
        var destination = saves.resolve(id);
        if (!Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) extract(id, destination);
    }

    static void install(Path gameDirectory) {
        try (InputStream index = BundledWorlds.class.getResourceAsStream(RESOURCES + "index.txt")) {
            if (index == null) return;
            gameDirectory = gameDirectory.toAbsolutePath().normalize();
            Path saves = Files.createDirectories(gameDirectory.resolve("saves"));
            Path receipts = Files.createDirectories(gameDirectory.resolve("config/zrc-worlds"));
            for (String id : new String(index.readAllBytes(), StandardCharsets.US_ASCII).lines().toList()) {
                if (!id.matches("[a-z0-9_]+")) continue;
                try {
                    Path receipt = receipts.resolve(id);
                    if (Files.exists(receipt)) continue;
                    Path destination = saves.resolve(id);
                    if (!Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) extract(id, destination);
                    Files.writeString(receipt, "installed\n");
                } catch (IOException ex) {
                    LogUtils.getLogger().warn("Could not install Classic world {}", id, ex);
                }
            }
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Could not prepare bundled Classic worlds", ex);
        }
    }

    private static void extract(String id, Path destination) throws IOException {
        Path staging = Files.createTempDirectory(destination.getParent(), ".zrc-import-");
        try (InputStream resource = BundledWorlds.class.getResourceAsStream(RESOURCES + id + ".zip")) {
            if (resource == null) throw new IOException("Missing world archive: " + id);
            try (var zip = new ZipInputStream(resource)) {
                for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                    Path file = staging.resolve(entry.getName()).normalize();
                    if (!file.startsWith(staging) || file.equals(staging)) throw new IOException("Invalid world archive path");
                    if (entry.isDirectory()) Files.createDirectories(file);
                    else {
                        Files.createDirectories(file.getParent());
                        Files.copy(zip, file);
                    }
                }
            }
            if (!Files.isRegularFile(staging.resolve("level.dat"))) throw new IOException("Missing level.dat: " + id);
            Files.move(staging, destination);
            LogUtils.getLogger().info("Installed bundled Classic world {}", id);
        } finally {
            if (Files.exists(staging)) {
                try (var files = Files.walk(staging)) {
                    for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
                }
            }
        }
    }
}
