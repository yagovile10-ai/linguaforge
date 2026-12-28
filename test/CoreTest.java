import br.linguaforge.core.*;
import java.nio.file.*;
import java.util.*;

public class CoreTest {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("ok: " + name);
    }
    public static void main(String[] args) throws Exception {
        Protector p = new Protector(Collections.singletonMap("Andesite Alloy", "Liga de Andesito"));
        Protector.Masked m = p.mask("\u00a7aUse %1$s andesite alloy");
        check(("\u00a7aUse %1$s Liga de Andesito").equals(m.restore(m.text)), "marcadores e glossario");
        check(m.restore("sem marcadores") == null, "rejeita marcador perdido");
        Protector.Masked two = p.mask("%s of %d");
        check(two.restore("[#1] de [#0]") == null, "rejeita %s fora de ordem");

        Path cache = Files.createTempDirectory("lf").resolve("cache.tsv");
        Backend fake = s -> "PT " + s;
        TranslationService a = new TranslationService(fake, p, cache, Collections.singletonMap("Gear", "Engrenagem"));
        check(a.translateNow("Gear").equals("Engrenagem"), "correcao manual tem prioridade");
        check(a.translateNow("Belt\t1").equals("PT Belt\t1"), "traducao");
        TranslationService b = new TranslationService(s -> { throw new Exception("offline"); }, p, cache, new HashMap<>());
        check(b.get("Belt\t1").equals("PT Belt\t1"), "cache persiste");
        check(b.translateNow("Shaft").equals("Shaft"), "sem servidor mantem o original");

        String q = "{\n\tid: \"ABC\"\n\ttitle: \"The \\\"Press\\\"\"\n\tdescription: [\"One\", \"\", \"Two\"]\n\ticon: \"create:cog\"\n}";
        String r = QuestTranslator.translate(q, s -> "PT " + s);
        check(r.contains("title: \"PT The \\\"Press\\\"\""), "titulo com aspas");
        check(r.contains("[\"PT One\", \"\", \"PT Two\"]"), "descricao em lista");
        check(r.contains("id: \"ABC\"") && r.contains("icon: \"create:cog\""), "outros campos intactos");
    }
}
