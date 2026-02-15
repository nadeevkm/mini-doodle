--liquibase formatted sql

--changeset system:004-create-meetings-table
CREATE TABLE meetings (
    id uuid PRIMARY KEY,
    organizer_user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organizer_slot_id uuid NOT NULL REFERENCES time_slots(id) ON DELETE CASCADE,
    title varchar(255) NOT NULL,
    description text,
    start_time timestamp NOT NULL,
    end_time timestamp NOT NULL,
    created_at timestamp NOT NULL,
    CHECK (start_time < end_time)
);


