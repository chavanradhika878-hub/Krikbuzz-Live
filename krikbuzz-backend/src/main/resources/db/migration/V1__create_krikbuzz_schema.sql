CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('FAN', 'ADMIN')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE teams (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    short_name VARCHAR(20)
);

CREATE TABLE players (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    team_id BIGINT NOT NULL REFERENCES teams(id)
);

CREATE TABLE matches (
    id VARCHAR(100) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    team_a_id BIGINT NOT NULL REFERENCES teams(id),
    team_b_id BIGINT NOT NULL REFERENCES teams(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('SCHEDULED', 'LIVE', 'COMPLETED')),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ
);

CREATE TABLE innings (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(100) NOT NULL REFERENCES matches(id),
    innings_number INTEGER NOT NULL CHECK (innings_number >= 1),
    batting_team_id BIGINT NOT NULL REFERENCES teams(id),
    bowling_team_id BIGINT NOT NULL REFERENCES teams(id),
    CONSTRAINT uk_innings_match_number UNIQUE (match_id, innings_number)
);

CREATE TABLE balls (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(100) NOT NULL REFERENCES matches(id),
    innings_id BIGINT NOT NULL REFERENCES innings(id),
    seq BIGINT NOT NULL,
    over_number INTEGER NOT NULL CHECK (over_number >= 0),
    ball_in_over INTEGER NOT NULL CHECK (ball_in_over >= 1),
    runs INTEGER NOT NULL CHECK (runs >= 0),
    wicket BOOLEAN NOT NULL DEFAULT FALSE,
    legal_delivery BOOLEAN NOT NULL DEFAULT TRUE,
    extra_type VARCHAR(20),
    commentary VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_ball_match_seq UNIQUE (match_id, seq)
);

CREATE INDEX idx_ball_match_innings ON balls(match_id, innings_id);

CREATE TABLE predictions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    match_id VARCHAR(100) NOT NULL REFERENCES matches(id),
    innings INTEGER NOT NULL,
    over_number INTEGER NOT NULL,
    bucket VARCHAR(10) NOT NULL CHECK (bucket IN ('0-5', '6-10', '11+')),
    points_awarded INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_prediction_user_match_over UNIQUE (user_id, match_id, innings, over_number)
);

CREATE TABLE chat_messages (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(100) NOT NULL REFERENCES matches(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    text VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE leaderboard (
    user_id BIGINT PRIMARY KEY REFERENCES users(id),
    points INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
