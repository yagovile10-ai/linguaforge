package br.linguaforge.forge;

import br.linguaforge.core.*;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.IResource;
import net.minecraft.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod("linguaforge")
public final class LinguaForge {
    private TranslationService service;
    private Map<String, String> missing = new HashMap<>();
    private TranslatingLanguage active;
    private int ticks, shownVersion;
    private boolean jobsStarted;

    public LinguaForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        try {
            Path config = FMLPaths.CONFIGDIR.get().resolve("linguaforge");
            Files.createDirectories(config);
            Properties p = new Properties();
            Path file = config.resolve("linguaforge.properties");
            if (Files.exists(file)) try (InputStream in = Files.newInputStream(file)) { p.load(in); }
            service = new TranslationService(
                new LibreBackend(p.getProperty("url", "http://localhost:5000/translate"), p.getProperty("target", "pb")),
                new Protector(read(config.resolve("glossario.json"))),
                FMLPaths.GAMEDIR.get().resolve("linguaforge/cache.tsv"),
                read(config.resolve("correcoes.json")));
            MinecraftForge.EVENT_BUS.addListener(this::onTick);
            MinecraftForge.EVENT_BUS.addListener(this::onTooltip);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> read(Path file) throws IOException {
        Map<String, String> map = new HashMap<>();
        if (!Files.exists(file)) return map;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : new JsonParser().parse(r).getAsJsonObject().entrySet())
                map.put(e.getKey(), e.getValue().getAsString());
        }
        return map;
    }

    private static boolean portuguese() {
        return "pt_br".equals(Minecraft.getInstance().getLanguageManager().getSelected().getCode());
    }

    private void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % 100 != 0 || !portuguese()) return;
        LanguageMap current = LanguageMap.getInstance();
        boolean reloaded = current != active;
        if (reloaded) missing = findMissing(Minecraft.getInstance().getResourceManager());
        // Uma nova instância faz o jogo refazer os textos já exibidos.
        if (reloaded || service.version() != shownVersion) {
            shownVersion = service.version();
            active = new TranslatingLanguage(reloaded ? current : active.base, missing, service);
            LanguageMap.inject(active);
        }
        if (!jobsStarted) {
            jobsStarted = true;
            Thread t = new Thread(() -> {
                Path game = FMLPaths.GAMEDIR.get();
                try { FileJobs.quests(game, service); } catch (Exception e) { e.printStackTrace(); }
                try { FileJobs.books(game, service); } catch (Exception e) { e.printStackTrace(); }
            }, "LinguaForge-arquivos");
            t.setDaemon(true);
            t.start();
        }
    }

    private static Map<String, String> findMissing(IResourceManager manager) {
        Map<String, String> result = new HashMap<>();
        for (String ns : manager.getNamespaces()) {
            Map<String, String> en = lang(manager, ns, "en_us");
            en.keySet().removeAll(lang(manager, ns, "pt_br").keySet());
            result.putAll(en);
        }
        return result;
    }

    private static Map<String, String> lang(IResourceManager manager, String ns, String code) {
        Map<String, String> map = new HashMap<>();
        try {
            for (IResource res : manager.getResources(new ResourceLocation(ns, "lang/" + code + ".json"))) {
                try (Reader r = new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8)) {
                    for (Map.Entry<String, JsonElement> e : new JsonParser().parse(r).getAsJsonObject().entrySet())
                        if (e.getValue().isJsonPrimitive()) map.put(e.getKey(), e.getValue().getAsString());
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // mod sem esse arquivo de idioma, ou JSON inválido
        }
        return map;
    }

    /** Dicas escritas direto no código (só texto simples). */
    private void onTooltip(ItemTooltipEvent event) {
        if (!portuguese()) return;
        List<ITextComponent> lines = event.getToolTip();
        for (int i = 1; i < lines.size(); i++) {
            ITextComponent line = lines.get(i);
            if (line instanceof StringTextComponent && line.getSiblings().isEmpty()
                    && line.getString().matches(".*[A-Za-z]{3}.*")) {
                lines.set(i, new StringTextComponent(service.get(line.getString())).setStyle(line.getStyle()));
            }
        }
    }
}
