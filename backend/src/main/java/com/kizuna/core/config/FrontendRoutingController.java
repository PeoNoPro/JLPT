package com.kizuna.core.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendRoutingController {

    @GetMapping({"/", "/learning-support", "/learning-support.html", "/vocabulary", "/vocab", "/learner/vocabulary", "/learner/learning-support"})
    public String vocabularyPage() {
        return "forward:/pages/learning-support/index.html";
    }

    @GetMapping({"/grammar", "/grammar.html", "/learner/grammar", "/openjlpt"})
    public String grammarPage() {
        return "forward:/pages/grammar/index.html";
    }

    @GetMapping({"/kanji-dictionary", "/kanji-dictionary.html", "/learner/dictionary", "/dictionary", "/kanji"})
    public String kanjiDictionaryPage() {
        return "forward:/pages/kanji-dictionary/index.html";
    }

    @GetMapping({"/flashcards", "/flashcards.html", "/decks", "/learner/flashcards", "/learner/decks"})
    public String flashcardsPage() {
        return "forward:/pages/flashcards/index.html";
    }

    @GetMapping({"/flashcards-detail", "/flashcards-detail.html", "/learner/flashcards-detail", "/learner/deck-detail"})
    public String flashcardsDetailPage() {
        return "forward:/pages/flashcards-detail/index.html";
    }

    @GetMapping({"/flashcards-study", "/flashcards-study.html", "/flashcards-practice", "/learner/flashcards-study"})
    public String flashcardsStudyPage() {
        return "forward:/pages/flashcards-study/index.html";
    }

    @GetMapping({"/flashcards-match", "/flashcards-match.html", "/learner/flashcards-match", "/match", "/learner/match"})
    public String flashcardsMatchPage() {
        return "forward:/pages/flashcards-match/index.html";
    }
}
