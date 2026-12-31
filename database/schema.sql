-- KizunaStudy minimal schema (4 tables only)

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'jlpt_level_enum') THEN
        CREATE TYPE jlpt_level_enum AS ENUM ('N5', 'N4', 'N3', 'N2', 'N1');
    END IF;
END$$;

CREATE TABLE IF NOT EXISTS kanji_dictionary (
    kanji_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kanji_character CHAR(1) NOT NULL UNIQUE,
    unicode_hex CHAR(5) NOT NULL UNIQUE,
    radical VARCHAR(4),
    stroke_count SMALLINT NOT NULL,
    han_viet VARCHAR(50),
    onyomi VARCHAR(150),
    kunyomi VARCHAR(300),
    meaning VARCHAR(200),
    jlpt_level jlpt_level_enum,
    svg_data TEXT,
    stroke_order_svg_url VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS vocabularies (
    id BIGSERIAL PRIMARY KEY,
    jmdict_id VARCHAR(50),
    jlpt_level VARCHAR(5),
    word VARCHAR(255) NOT NULL,
    reading VARCHAR(255) NOT NULL,
    romaji VARCHAR(255),
    han_viet VARCHAR(255),
    part_of_speech VARCHAR(100),
    meaning TEXT NOT NULL,
    example_sentence TEXT,
    example_furigana TEXT,
    example_meaning TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS grammars (
    id BIGSERIAL PRIMARY KEY,
    grammar_code VARCHAR(50) UNIQUE,
    jlpt_level VARCHAR(5),
    pattern VARCHAR(255) NOT NULL,
    romaji VARCHAR(255),
    meaning TEXT NOT NULL,
    formation TEXT,
    notes TEXT,
    example_sentence TEXT,
    example_furigana TEXT,
    example_meaning TEXT,
    extended_examples TEXT,
    tags VARCHAR(255),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS learner_flashcard_decks (
    id VARCHAR(120) PRIMARY KEY,
    owner_key VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    color VARCHAR(50) DEFAULT 'blue',
    cards_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
