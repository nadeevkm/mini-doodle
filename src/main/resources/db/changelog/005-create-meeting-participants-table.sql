--liquibase formatted sql

--changeset system:005-create-meeting-participants-table
CREATE TABLE meeting_participants (
    meeting_id uuid NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (meeting_id, user_id)
);

