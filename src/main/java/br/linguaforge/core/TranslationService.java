package br.linguaforge.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Correção manual > cache > fila em segundo plano. Nunca bloqueia o jogo. */
public final class TranslationService {
    private final Backend backend;
    private final Protector protector;
    private final Path cacheFile;
    private final Map<String, String> overrides;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final Set<String> seen = ConcurrentHashMap.newKeySet();
    private final AtomicInteger version = new AtomicInteger();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LinguaForge");
        t.setDaemon(true);
        return t;
    });

    public TranslationService(Backend backend, Protector protector, Path cacheFile,
                              Map<String, String> overrides) throws IOException {
        this.backend = backend;
        this.protector = protector;
        this.cacheFile = cacheFile;
        this.overrides = overrides;
        if (Files.exists(cacheFile)) {
            for (String line : Files.readAllLines(cacheFile, StandardCharsets.UTF_8)) {
                String[] p = line.split("\t", -1);
                if (p.length == 2) cache.put(decode(p[0]), decode(p[1]));
            }
        }
    }

    /** Tradução pronta, ou o original enquanto ela não chega. */
    public String get(String english) {
        String done = ready(english);
        if (done != null) return done;
        if (seen.add(english)) worker.execute(() -> translateNow(english));
        return english;
    }

    private String ready(String english) {
        String manual = overrides.get(english);
        return manual != null ? manual : cache.get(english);
    }

    /** Versão bloqueante, usada só fora da thread do jogo. */
    public String translateNow(String english) {
        String done = ready(english);
        if (done != null) return done;
        if (english.trim().isEmpty()) return english;
        try {
            Protector.Masked m = protector.mask(english);
            String result = m.restore(backend.translate(m.text));
            if (result == null) return english;
            store(english, result);
            return result;
        } catch (Exception e) {
            seen.remove(english); // tenta de novo mais tarde
            return english;
        }
    }

    private synchronized void store(String en, String pt) throws IOException {
        cache.put(en, pt);
        Files.createDirectories(cacheFile.toAbsolutePath().getParent());
        Files.write(cacheFile, Collections.singletonList(encode(en) + "\t" + encode(pt)),
            StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        version.incrementAndGet();
    }

    public int version() { return version.get(); }

    private static String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }
}
