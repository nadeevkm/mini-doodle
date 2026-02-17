--liquibase formatted sql

--changeset system:008-seed-demo-data context:demo
-- Demo seed data for local/dev usage.
-- Enable with: spring.liquibase.contexts=demo

-- Users
INSERT INTO users (id, email, name) VALUES
  ('a11ce111-1111-1111-1111-111111111111', 'alice@example.com', 'Alice Organizer'),
  ('b0b22222-2222-2222-2222-222222222222', 'bob@example.com', 'Bob Participant'),
  ('ca1eb333-3333-3333-3333-333333333333', 'caleb@example.com', 'Caleb Participant');

-- Time slots (all FREE initially)
-- Alice: two hours free (10-12)
INSERT INTO time_slots (id, user_id, start_time, end_time, status, meeting_id) VALUES
  ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'a11ce111-1111-1111-1111-111111111111', '2026-02-15 10:00:00', '2026-02-15 12:00:00', 'FREE', NULL);

-- Bob + Caleb: one hour free (10-11)
INSERT INTO time_slots (id, user_id, start_time, end_time, status, meeting_id) VALUES
  ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'b0b22222-2222-2222-2222-222222222222', '2026-02-15 10:00:00', '2026-02-15 11:00:00', 'FREE', NULL),
  ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'ca1eb333-3333-3333-3333-333333333333', '2026-02-15 10:00:00', '2026-02-15 11:00:00', 'FREE', NULL);

-- One meeting booked for 10-11
INSERT INTO meetings (id, organizer_user_id, organizer_slot_id, title, description, start_time, end_time, created_at) VALUES
  ('99999999-9999-9999-9999-999999999999', 'a11ce111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
   'Seeded planning', 'Seeded demo meeting', '2026-02-15 10:00:00', '2026-02-15 11:00:00', '2026-02-14 09:00:00');

-- Participants
INSERT INTO meeting_participants (meeting_id, user_id) VALUES
  ('99999999-9999-9999-9999-999999999999', 'a11ce111-1111-1111-1111-111111111111'),
  ('99999999-9999-9999-9999-999999999999', 'b0b22222-2222-2222-2222-222222222222'),
  ('99999999-9999-9999-9999-999999999999', 'ca1eb333-3333-3333-3333-333333333333');

-- Mark organizer slot BUSY + link meeting
UPDATE time_slots
SET status = 'BUSY', meeting_id = '99999999-9999-9999-9999-999999999999'
WHERE id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

-- User events (organizer + participants)
INSERT INTO user_events (id, user_id, meeting_id, start_time, end_time) VALUES
  ('e1111111-1111-1111-1111-111111111111', 'a11ce111-1111-1111-1111-111111111111', '99999999-9999-9999-9999-999999999999', '2026-02-15 10:00:00', '2026-02-15 11:00:00'),
  ('e2222222-2222-2222-2222-222222222222', 'b0b22222-2222-2222-2222-222222222222', '99999999-9999-9999-9999-999999999999', '2026-02-15 10:00:00', '2026-02-15 11:00:00'),
  ('e3333333-3333-3333-3333-333333333333', 'ca1eb333-3333-3333-3333-333333333333', '99999999-9999-9999-9999-999999999999', '2026-02-15 10:00:00', '2026-02-15 11:00:00');
