--liquibase formatted sql

--changeset system:001-extensions
CREATE EXTENSION IF NOT EXISTS btree_gist;

