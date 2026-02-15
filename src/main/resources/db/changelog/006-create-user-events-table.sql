--liquibase formatted sql

--changeset system:006-create-user-events-table
CREATE TABLE user_events (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    meeting_id uuid NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    start_time timestamp NOT NULL,
    end_time timestamp NOT NULL,
    CHECK (start_time < end_time)
);


