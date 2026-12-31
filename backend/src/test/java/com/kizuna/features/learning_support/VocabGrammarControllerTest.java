package com.kizuna.features.learning_support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kizuna.features.learning_support.controller.GrammarController;
import com.kizuna.features.learning_support.controller.VocabularyController;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VocabGrammarControllerTest {

    @Test
    void getTopics_and_getGrammar_return200WithoutAuth() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        doNothing().when(jdbcTemplate).query(anyString(), any(RowCallbackHandler.class));
        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(
                Map.of(
                        "id", 1L,
                        "grammarCode", "1",
                        "jlptLevel", "N5",
                        "pattern", "〜は",
                        "meaning", "Thì; là"
                )
        ));

        VocabularyController vocabController = new VocabularyController(jdbcTemplate);
        GrammarController grammarController = new GrammarController(jdbcTemplate, new ObjectMapper());

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(vocabController, grammarController).build();

        mockMvc.perform(get("/api/learner/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("JLPT_N5"));

        mockMvc.perform(get("/api/learner/grammar"))
                .andExpect(status().isOk());
    }
}
