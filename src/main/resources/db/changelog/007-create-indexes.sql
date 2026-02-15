--liquibase formatted sql

--changeset system:007-create-indexes
CREATE INDEX idx_time_slots_user_start ON time_slots(user_id, start_time);
CREATE INDEX idx_user_events_user_start ON user_events(user_id, start_time);
CREATE INDEX idx_meetings_organizer_start ON meetings(organizer_user_id, start_time);
CREATE INDEX idx_meeting_participants_user ON meeting_participants(user_id, meeting_id);

ALTER TABLE time_slots
ADD CONSTRAINT time_slots_no_overlap
EXCLUDE USING gist (user_id WITH =, tsrange(start_time, end_time, '[)') WITH &&);

ALTER TABLE user_events
ADD CONSTRAINT user_events_no_overlap
EXCLUDE USING gist (user_id WITH =, tsrange(start_time, end_time, '[)') WITH &&);


