package com.kizuna.features.learning_support;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrontendOfflineAssetsTest {

    private static final List<String> KEPT_PAGES = List.of(
            "learning-support",
            "grammar",
            "kanji-dictionary",
            "flashcards",
            "flashcards-detail",
            "flashcards-study",
            "flashcards-match"
    );

    @Test
    void localVendorAssetsExist_andKeptPagesHaveNoExternalCdns() throws Exception {
        Path frontendDir = Path.of("..", "frontend");
        assertThat(frontendDir.resolve("assets/vendor/xlsx.full.min.js")).exists();
        assertThat(frontendDir.resolve("assets/vendor/tailwindcss.js")).exists();
        assertThat(frontendDir.resolve("assets/vendor/material-symbols.css")).exists();
        assertThat(frontendDir.resolve("components/study-layout/study-layout.js")).exists();

        for (String page : KEPT_PAGES) {
            Path htmlPath = frontendDir.resolve("pages").resolve(page).resolve("index.html");
            assertThat(htmlPath).exists();
            String html = Files.readString(htmlPath);
            assertThat(html)
                    .doesNotContain("cdn.tailwindcss.com")
                    .doesNotContain("cdn.jsdelivr.net")
                    .doesNotContain("unpkg.com")
                    .doesNotContain("fonts.googleapis.com")
                    .doesNotContain("learner-layout.js")
                    .doesNotContain("kanjiStrokePlayer.js")
                    .doesNotContain("handwriting-search.js");
        }

        String mainJs = Files.readString(frontendDir.resolve("js/main.js"));
        assertThat(mainJs)
                .doesNotContain("./api.js")
                .doesNotContain("./learning-tools-access.js");

        assertThat(Files.readString(frontendDir.resolve("pages/kanji-dictionary/kanji-dictionary.js")))
                .doesNotContain("href=\"/shodo");
        assertThat(Files.readString(frontendDir.resolve("pages/flashcards-study/flashcards-study.js")))
                .doesNotContain("/shodo?char=");
        assertThat(Files.readString(frontendDir.resolve("pages/grammar/grammar.js")))
                .doesNotContain("/ai-writing?");
    }
}
