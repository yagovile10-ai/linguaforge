package br.linguaforge.forge;

import br.linguaforge.core.*;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import java.util.zip.*;

/** Missões e livros: rodam em uma thread própria. */
final class FileJobs {
    static void quests(Path gameDir, TranslationService service) throws IOException {
        Path dir = gameDir.resolve("config/ftbquests/quests");
        if (!Files.isDirectory(dir)) return;
        List<Path> files;
        try (Stream<Path> s = Files.walk(dir)) {
            files = s.filter(p -> p.toString().endsWith(".snbt")).collect(Collectors.toList());
        }
        for (Path file : files) {
            Path backup = gameDir.resolve("linguaforge/original").resolve(dir.relativize(file).toString());
            if (!Files.exists(backup)) {
                Files.createDirectories(backup.getParent());
                Files.copy(file, backup);
            }
            // Sempre traduz a partir do original, nunca de um arquivo já traduzido.
            String source = new String(Files.readAllBytes(backup), StandardCharsets.UTF_8);
            String result = QuestTranslator.translate(source, service::translateNow);
            Files.write(file, result.getBytes(StandardCharsets.UTF_8));
        }
    }

    static void books(Path gameDir, TranslationService service) throws IOException {
        Path pack = gameDir.resolve("resourcepacks/LinguaForge");
        Files.createDirectories(pack);
        Files.write(pack.resolve("pack.mcmeta"),
            "{\"pack\":{\"pack_format\":6,\"description\":\"LinguaForge\"}}".getBytes(StandardCharsets.UTF_8));
        List<Path> jars;
        try (Stream<Path> s = Files.list(gameDir.resolve("mods"))) {
            jars = s.filter(p -> p.toString().endsWith(".jar")).collect(Collectors.toList());
        }
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                for (ZipEntry e : Collections.list(zip.entries())) {
                    String n = e.getName();
                    if (!n.matches("(assets|data)/[^/]+/patchouli_books/[^/]+/en_us/.+\\.json") || n.contains("..")) continue;
                    String out = n.replaceFirst("^data/", "assets/").replaceFirst("/en_us/", "/pt_br/");
                    Path target = pack.resolve(out);
                    if (zip.getEntry(n.replaceFirst("/en_us/", "/pt_br/")) != null) continue;
                    try (Reader r = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
                        JsonElement json = new JsonParser().parse(r);
                        walk(json, service);
                        Files.createDirectories(target.getParent());
                        Files.write(target, json.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
            }
        }
    }

    private static void walk(JsonElement node, TranslationService service) {
        if (node.isJsonArray()) {
            for (JsonElement child : node.getAsJsonArray()) walk(child, service);
        } else if (node.isJsonObject()) {
            JsonObject o = node.getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonElement v = e.getValue();
                if (e.getKey().matches("name|title|text|description|subtitle")
                        && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
                    e.setValue(new JsonPrimitive(service.translateNow(v.getAsString())));
                } else {
                    walk(v, service);
                }
            }
        }
    }
}
