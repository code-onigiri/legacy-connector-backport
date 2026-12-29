package dev.modding.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class FolderLanguagesTest {
    @TempDir Path game;

    private void write(String path, String text) throws IOException {
        Path file = game.resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void foldersWithoutAValidNameAreServedTogether() throws IOException {
        write("Amun-Ra[amunra]/lang/ja_JP.lang", "\uFEFF# comment\r\na=\u3042\r\nno value\r\nb=1=2\r\n");
        write("Some Mod[some]/lang/ja_JP.lang", "c=3");
        write("valid/lang/ja_JP.lang", "d=4");
        var languages = new FolderLanguages(game);
        assertEquals(Set.of("lang/ja_jp.json"), languages.paths());
        try (var in = languages.open("lang/ja_jp.json").get()) {
            assertEquals(JsonParser.parseString("{a:'\u3042',b:'1=2',c:'3'}"), JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        }
        assertNull(languages.open("lang/en_us.json"));
    }

    @Test
    void englishIsKnownBeforeTheGameReadsItsLanguages() throws IOException {
        write("config/txloader/load/custommainmenu/lang/en_US.lang", "folderlanguagestest.a=load\nfolderlanguagestest.b=load");
        write("config/txloader/forceload/names/lang/en_US.lang", "folderlanguagestest.b=forced");
        FolderLanguages.readEarly(game);
        assertEquals("load", GeneratedTranslations.get("en_US", "folderlanguagestest.a"));
        assertEquals("forced", GeneratedTranslations.get("en_US", "folderlanguagestest.b"));
    }

    @Test
    void namespacesOfLaterPacksComeLast() {
        Set<String> order = FolderLanguages.inOrder(Stream.of(Set.of("minecraft"), Set.of("mod"), Set.of("mod", "a_names"), Set.of("unknown")),
                new TreeSet<>(List.of("a_names", "extra", "minecraft", "mod")));
        assertEquals(List.of("minecraft", "mod", "a_names", "extra"), List.copyOf(order));
    }
}
