package org.dynamisengine.cupping;

import java.io.*;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

/** Identity of the installed library classes and bundled data, independent of packaging. */
final class Build {
    static final String ID = identify();
    private static String identify() {
        var digest = Wire.digest();
        try {
            Path location = Path.of(Build.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            String prefix = "org/dynamisengine/cupping/";
            if (Files.isDirectory(location)) {
                try (var files = Files.walk(location.resolve(prefix))) {
                    for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                        add(digest, location.relativize(file).toString().replace(File.separatorChar, '/'), Files.readAllBytes(file));
                    }
                }
            } else {
                try (var jar = new JarFile(location.toFile())) {
                    for (String name : jar.stream().filter(e -> !e.isDirectory()).map(e -> e.getName())
                            .filter(n -> n.startsWith(prefix)).sorted().toList()) {
                        try (var in = jar.getInputStream(jar.getJarEntry(name))) { add(digest, name, in.readAllBytes()); }
                    }
                }
            }
            return Wire.hex(digest.digest());
        } catch (IOException | URISyntaxException e) { throw new ExceptionInInitializerError(e); }
    }
    private static void add(java.security.MessageDigest digest, String name, byte[] data) {
        digest.update(name.getBytes(StandardCharsets.UTF_8));
        digest.update((byte)0);
        digest.update(Wire.digest().digest(data));
    }
}
