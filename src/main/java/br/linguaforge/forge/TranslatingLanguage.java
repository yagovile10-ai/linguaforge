package br.linguaforge.forge;

import br.linguaforge.core.TranslationService;
import java.util.Map;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.text.ITextProperties;
import net.minecraft.util.text.LanguageMap;

/** Envolve o idioma do jogo e traduz as chaves que não têm pt_br. */
final class TranslatingLanguage extends LanguageMap {
    final LanguageMap base;
    private final Map<String, String> missing;
    private final TranslationService service;

    TranslatingLanguage(LanguageMap base, Map<String, String> missing, TranslationService service) {
        this.base = base;
        this.missing = missing;
        this.service = service;
    }

    @Override public String getOrDefault(String key) {
        String en = missing.get(key);
        return en != null ? service.get(en) : base.getOrDefault(key);
    }
    @Override public boolean has(String key) { return base.has(key); }
    @Override public boolean isDefaultRightToLeft() { return base.isDefaultRightToLeft(); }
    @Override public IReorderingProcessor getVisualOrder(ITextProperties text) { return base.getVisualOrder(text); }
}
