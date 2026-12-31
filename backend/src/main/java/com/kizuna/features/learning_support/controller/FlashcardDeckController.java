package com.kizuna.features.learning_support.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kizuna.core.exception.BusinessException;
import com.kizuna.core.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/learner/decks")
@RequiredArgsConstructor
public class FlashcardDeckController {

    private static final String LOCAL_OWNER_KEY = "local-owner";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    private volatile boolean tableInitialized = false;

    private void ensureTable() {
        if (tableInitialized) return;
        synchronized (this) {
            if (tableInitialized) return;
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS learner_flashcard_decks (
                        id VARCHAR(120) PRIMARY KEY,
                        owner_key VARCHAR(255) NOT NULL,
                        title VARCHAR(255) NOT NULL,
                        description TEXT,
                        color VARCHAR(50) DEFAULT 'blue',
                        cards_json TEXT NOT NULL DEFAULT '[]',
                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                    )
                    """);
            tableInitialized = true;
        }
    }

    private Optional<Map<String, Object>> findDeckRowById(String id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, owner_key, title, description, color, cards_json, created_at, updated_at FROM learner_flashcard_decks WHERE id = ?",
                id
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private List<Map<String, Object>> parseCardsJson(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Không thể đọc cards_json của bộ thẻ: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private String toCardsJson(Object cardsObj) {
        try {
            return objectMapper.writeValueAsString(cardsObj != null ? cardsObj : List.of());
        } catch (Exception e) {
            log.warn("Không thể chuyển đổi cards thành JSON: {}", e.getMessage());
            return "[]";
        }
    }

    private Map<String, Object> mapRowToDeck(Map<String, Object> row) {
        Map<String, Object> deck = new LinkedHashMap<>();
        deck.put("id", row.get("id"));
        deck.put("title", row.get("title"));
        deck.put("description", row.get("description") != null ? row.get("description") : "");
        deck.put("color", row.get("color") != null ? row.get("color") : "blue");
        deck.put("cards", parseCardsJson((String) row.get("cards_json")));
        deck.put("createdAt", row.get("created_at"));
        deck.put("updatedAt", row.get("updated_at"));
        return deck;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getDecks() {
        ensureTable();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT id, owner_key, title, description, color, cards_json, created_at, updated_at
                FROM learner_flashcard_decks
                WHERE owner_key = ?
                ORDER BY updated_at DESC, created_at DESC
                """,
                LOCAL_OWNER_KEY
        );
        return ResponseEntity.ok(rows.stream().map(this::mapRowToDeck).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getDeck(@PathVariable String id) {
        ensureTable();
        Map<String, Object> row = findDeckRowById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ với mã: " + id));
        return ResponseEntity.ok(mapRowToDeck(row));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrSaveDeck(@RequestBody Map<String, Object> body) {
        ensureTable();
        String id = body.get("id") != null && !String.valueOf(body.get("id")).isBlank()
                ? String.valueOf(body.get("id")).trim()
                : "deck-" + System.currentTimeMillis();
        String title = body.get("title") != null && !String.valueOf(body.get("title")).isBlank()
                ? String.valueOf(body.get("title")).trim()
                : "Bộ Thẻ Mới";
        String description = body.get("description") != null ? String.valueOf(body.get("description")) : "";
        String color = body.get("color") != null ? String.valueOf(body.get("color")) : "blue";
        String cardsJson = toCardsJson(body.get("cards"));

        Optional<Map<String, Object>> existingOpt = findDeckRowById(id);
        if (existingOpt.isPresent()) {
            jdbcTemplate.update(
                    """
                    UPDATE learner_flashcard_decks
                    SET title = ?, description = ?, color = ?, cards_json = ?, updated_at = NOW()
                    WHERE id = ? AND owner_key = ?
                    """,
                    title, description, color, cardsJson, id, LOCAL_OWNER_KEY
            );
        } else {
            jdbcTemplate.update(
                    """
                    INSERT INTO learner_flashcard_decks (id, owner_key, title, description, color, cards_json, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW())
                    """,
                    id, LOCAL_OWNER_KEY, title, description, color, cardsJson
            );
        }

        Map<String, Object> saved = new LinkedHashMap<>();
        saved.put("id", id);
        saved.put("title", title);
        saved.put("description", description);
        saved.put("color", color);
        saved.put("cards", parseCardsJson(cardsJson));
        saved.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateDeck(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        ensureTable();
        String title = body.get("title") != null && !String.valueOf(body.get("title")).isBlank()
                ? String.valueOf(body.get("title")).trim()
                : "Bộ Thẻ Mới";
        String description = body.get("description") != null ? String.valueOf(body.get("description")) : "";
        String color = body.get("color") != null ? String.valueOf(body.get("color")) : "blue";
        String cardsJson = toCardsJson(body.get("cards"));

        Optional<Map<String, Object>> existingOpt = findDeckRowById(id);
        if (existingOpt.isPresent()) {
            jdbcTemplate.update(
                    """
                    UPDATE learner_flashcard_decks
                    SET title = ?, description = ?, color = ?, cards_json = ?, updated_at = NOW()
                    WHERE id = ? AND owner_key = ?
                    """,
                    title, description, color, cardsJson, id, LOCAL_OWNER_KEY
            );
        } else {
            jdbcTemplate.update(
                    """
                    INSERT INTO learner_flashcard_decks (id, owner_key, title, description, color, cards_json, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW())
                    """,
                    id, LOCAL_OWNER_KEY, title, description, color, cardsJson
            );
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("title", title);
        result.put("description", description);
        result.put("color", color);
        result.put("cards", parseCardsJson(cardsJson));
        result.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/cards")
    public ResponseEntity<Map<String, Object>> addCards(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        ensureTable();
        Map<String, Object> existingRow = findDeckRowById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ: " + id));

        List<Map<String, Object>> existingCards = parseCardsJson((String) existingRow.get("cards_json"));
        Object cardsObj = body != null ? body.get("cards") : null;
        List<Map<String, Object>> newCards = new ArrayList<>();
        if (cardsObj instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> cardMap = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        cardMap.put(String.valueOf(entry.getKey()), entry.getValue());
                    }
                    if (cardMap.get("id") == null || String.valueOf(cardMap.get("id")).isBlank()) {
                        cardMap.put("id", "card-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 5));
                    }
                    newCards.add(cardMap);
                }
            }
        }

        existingCards.addAll(newCards);
        String updatedCardsJson = toCardsJson(existingCards);

        jdbcTemplate.update(
                "UPDATE learner_flashcard_decks SET cards_json = ?, updated_at = NOW() WHERE id = ? AND owner_key = ?",
                updatedCardsJson, id, LOCAL_OWNER_KEY
        );

        Map<String, Object> result = mapRowToDeck(existingRow);
        result.put("cards", existingCards);
        result.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}/cards/{cardIdOrIndex}")
    public ResponseEntity<Map<String, Object>> deleteCard(
            @PathVariable String id,
            @PathVariable String cardIdOrIndex) {
        ensureTable();
        Map<String, Object> existingRow = findDeckRowById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ: " + id));

        List<Map<String, Object>> cards = parseCardsJson((String) existingRow.get("cards_json"));
        boolean removed = cards.removeIf(c -> cardIdOrIndex.equals(String.valueOf(c.get("id"))));
        if (!removed) {
            try {
                int idx = Integer.parseInt(cardIdOrIndex);
                if (idx >= 0 && idx < cards.size()) {
                    cards.remove(idx);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        jdbcTemplate.update(
                "UPDATE learner_flashcard_decks SET cards_json = ?, updated_at = NOW() WHERE id = ? AND owner_key = ?",
                toCardsJson(cards), id, LOCAL_OWNER_KEY
        );

        Map<String, Object> result = mapRowToDeck(existingRow);
        result.put("cards", cards);
        result.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/duplicate")
    public ResponseEntity<Map<String, Object>> duplicateDeck(@PathVariable String id) {
        ensureTable();
        Map<String, Object> existingRow = findDeckRowById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ để nhân bản: " + id));

        String newId = "deck-" + System.currentTimeMillis();
        String newTitle = (existingRow.get("title") != null ? existingRow.get("title") : "Bộ thẻ") + " (Bản sao)";
        String description = existingRow.get("description") != null ? String.valueOf(existingRow.get("description")) : "";
        String color = existingRow.get("color") != null ? String.valueOf(existingRow.get("color")) : "blue";
        String cardsJson = existingRow.get("cards_json") != null ? String.valueOf(existingRow.get("cards_json")) : "[]";

        jdbcTemplate.update(
                """
                INSERT INTO learner_flashcard_decks (id, owner_key, title, description, color, cards_json, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW())
                """,
                newId, LOCAL_OWNER_KEY, newTitle, description, color, cardsJson
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", newId);
        result.put("title", newTitle);
        result.put("description", description);
        result.put("color", color);
        result.put("cards", parseCardsJson(cardsJson));
        result.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/merge")
    @Transactional
    public ResponseEntity<Map<String, Object>> mergeDecks(@RequestBody Map<String, Object> body) {
        ensureTable();
        String sourceId = body != null && body.get("sourceId") != null ? String.valueOf(body.get("sourceId")).trim() : "";
        String targetId = body != null && body.get("targetId") != null ? String.valueOf(body.get("targetId")).trim() : "";
        boolean deleteSource = body != null && Boolean.TRUE.equals(body.get("deleteSource"));

        if (sourceId.isBlank() || targetId.isBlank()) {
            throw new BusinessException(400, "Vui lòng chọn đầy đủ bộ thẻ nguồn và bộ thẻ đích để gộp.");
        }
        if (sourceId.equals(targetId)) {
            throw new BusinessException(400, "Không thể gộp một bộ thẻ vào chính nó.");
        }

        Map<String, Object> sourceRow = findDeckRowById(sourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ nguồn: " + sourceId));
        Map<String, Object> targetRow = findDeckRowById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ đích: " + targetId));

        List<Map<String, Object>> mergedCards = new ArrayList<>(parseCardsJson((String) targetRow.get("cards_json")));
        for (Map<String, Object> srcCard : parseCardsJson((String) sourceRow.get("cards_json"))) {
            mergedCards.add(new LinkedHashMap<>(srcCard));
        }

        jdbcTemplate.update(
                "UPDATE learner_flashcard_decks SET cards_json = ?, updated_at = NOW() WHERE id = ? AND owner_key = ?",
                toCardsJson(mergedCards), targetId, LOCAL_OWNER_KEY
        );
        if (deleteSource) {
            jdbcTemplate.update("DELETE FROM learner_flashcard_decks WHERE id = ? AND owner_key = ?", sourceId, LOCAL_OWNER_KEY);
        }

        Map<String, Object> result = mapRowToDeck(targetRow);
        result.put("cards", mergedCards);
        result.put("updatedAt", OffsetDateTime.now().toString());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteDeck(@PathVariable String id) {
        ensureTable();
        findDeckRowById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ để xóa: " + id));
        jdbcTemplate.update("DELETE FROM learner_flashcard_decks WHERE id = ? AND owner_key = ?", id, LOCAL_OWNER_KEY);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Đã xóa bộ thẻ thành công.",
                "id", id
        ));
    }
}
