--liquibase formatted sql

--changeset system:003-create-time-slots-table
CREATE TABLE time_slots (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    start_time timestamp NOT NULL,
    end_time timestamp NOT NULL,
    status varchar(50) NOT NULL,
    meeting_id uuid,
    CHECK (start_time < end_time)
);

