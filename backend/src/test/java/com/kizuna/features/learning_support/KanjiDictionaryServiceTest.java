package com.kizuna.features.learning_support;

import com.kizuna.features.learning_support.entity.JlptLevel;
import com.kizuna.features.learning_support.entity.KanjiDictionary;
import com.kizuna.features.learning_support.repository.KanjiDictionaryRepository;
import com.kizuna.features.learning_support.service.impl.KanjiDictionaryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KanjiDictionaryServiceTest {

    @Mock
    private KanjiDictionaryRepository kanjiRepository;

    @InjectMocks
    private KanjiDictionaryServiceImpl kanjiService;

    @Test
    void findByCharacter_whenSvgMissing_doesNotCallCdnAndReturnsNullSvg() {
        KanjiDictionary kanji = KanjiDictionary.builder()
                .kanjiId(UUID.randomUUID())
                .kanjiCharacter("山")
                .unicodeHex("05c71")
                .strokeCount((short) 3)
                .hanViet("SƠN")
                .jlptLevel(JlptLevel.N5)
                .svgData(null)
                .build();

        when(kanjiRepository.findByKanjiCharacter("山")).thenReturn(Optional.of(kanji));

        Optional<KanjiDictionary> result = kanjiService.findByCharacter("山");

        assertThat(result).isPresent();
        assertThat(result.get().getKanjiCharacter()).isEqualTo("山");
        assertThat(result.get().getSvgData()).isNull();
        verify(kanjiRepository, never()).save(any());
    }
}
