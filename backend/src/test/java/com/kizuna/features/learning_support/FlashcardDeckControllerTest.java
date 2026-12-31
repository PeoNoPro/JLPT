package com.kizuna.features.learning_support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kizuna.features.learning_support.controller.FlashcardDeckController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FlashcardDeckControllerTest {

    @Test
    void listDecks_withoutAuth_usesLocalOwnerKey_andHandlesMalformedCardsJson() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        Map<String, Object> row = new HashMap<>();
        row.put("id", "deck-1");
        row.put("owner_key", "local-owner");
        row.put("title", "JLPT N5");
        row.put("description", "Từ vựng cơ bản");
        row.put("color", "blue");
        row.put("cards_json", "not-valid-json");
        row.put("created_at", "2026-12-31T10:00:00Z");
        row.put("updated_at", "2026-12-31T10:00:00Z");

        when(jdbcTemplate.queryForList(anyString(), eq("local-owner"))).thenReturn(List.of(row));

        FlashcardDeckController controller = new FlashcardDeckController(jdbcTemplate, new ObjectMapper());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/learner/decks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("deck-1"))
                .andExpect(jsonPath("$[0].title").value("JLPT N5"))
                .andExpect(jsonPath("$[0].cards").isArray())
                .andExpect(jsonPath("$[0].cards").isEmpty());

        verify(jdbcTemplate).queryForList(anyString(), eq("local-owner"));
    }

    @Test
    void createDeck_withoutAuth_savesWithLocalOwner() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(contains("WHERE id = ?"), anyString())).thenReturn(List.of());
        when(jdbcTemplate.update(anyString(), any(), any(), any(), any(), any(), any())).thenReturn(1);

        FlashcardDeckController controller = new FlashcardDeckController(jdbcTemplate, new ObjectMapper());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(post("/api/learner/decks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"deck-new","title":"Kanji N5","cards":[{"front":"山","back":"Sơn"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("deck-new"))
                .andExpect(jsonPath("$.cards[0].front").value("山"));
    }
}
