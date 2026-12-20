import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.jar.JarFile;

// Run with Java 25: java KiemTraJar.java plugins
// Read only. No server, plugin code, network access or file changes.
class KiemTraJar {
    private static final Map<String, String> RELEASE = Map.of(
        "MMOItems", "673f07c80cd265608bfe39e40d20204a6526de00888583c009f15e0de3a8cb9c",
        "MythicLib", "3fb29230b746a6dcac1228276970fc7ce8bde28ffe1ca4f1e825119b566f6081"
    );
    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, java.nio.charset.StandardCharsets.UTF_8));
        Path dir = Path.of(args.length == 0 ? "plugins" : args[0]);
        if (!Files.isDirectory(dir)) {
            System.err.println("Không tìm thấy thư mục plugin.");
            System.exit(2);
        }
        Set<String> found = new HashSet<>();
        boolean ok = true;
        try (var entries = Files.list(dir)) {
            for (Path f : entries.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")).sorted().toList()) {
                try (var jar = new JarFile(f.toFile(), false)) {
                    var info = jar.getJarEntry("plugin.yml");
                    if (info == null) info = jar.getJarEntry("paper-plugin.yml");
                    if (info == null) {
                        System.err.println("Thiếu plugin.yml hoặc paper-plugin.yml trong " + f.getFileName());
                        ok = false;
                        continue;
                    }
                    String plugin = "";
                    try (var in = jar.getInputStream(info)) {
                        var meta = new String(in.readNBytes(65536), java.nio.charset.StandardCharsets.UTF_8);
                        var match = java.util.regex.Pattern.compile(
                                "(?m)^\uFEFF?name:[ \\t]*([\"']?)([A-Za-z0-9_.-]+)\\1[ \\t]*(?:#.*)?$").matcher(meta);
                        if (match.find()) plugin = match.group(2);
                    }
                    if (!RELEASE.containsKey(plugin)) continue;
                    if (!found.add(plugin)) {
                        System.err.println("Trùng plugin " + plugin + " tại " + f.getFileName());
                        ok = false;
                    }
                    var digest = MessageDigest.getInstance("SHA-256");
                    try (var stream = new DigestInputStream(Files.newInputStream(f), digest)) {
                        stream.transferTo(OutputStream.nullOutputStream());
                    }
                    boolean same = RELEASE.get(plugin).equals(HexFormat.of().formatHex(digest.digest()));
                    System.out.println((same ? "Đúng bản 26.3-r1" : "Khác bản 26.3-r1") + " | " + f.getFileName() + " | " + Files.size(f) + " byte");
                    if (!same) ok = false;
                } catch (IOException ex) {
                    System.err.println("Không đọc được " + f.getFileName() + " | " + ex.getMessage().replace(f.toString(), f.getFileName().toString()));
                    ok = false;
                }
            }
        }
        for (var name : RELEASE.keySet()) if (!found.contains(name)) {
            System.err.println("Không tìm thấy " + name + " hợp lệ trong thư mục plugin.");
            ok = false;
        }
        if (!ok) System.exit(1);
    }
}
