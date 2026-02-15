--liquibase formatted sql

--changeset system:002-create-users-table
CREATE TABLE users (
    id uuid PRIMARY KEY,
    email varchar(255) UNIQUE NOT NULL,
    name varchar(255)
);

