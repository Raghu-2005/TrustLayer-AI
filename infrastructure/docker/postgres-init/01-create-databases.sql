-- Runs once, on first container start (docker-entrypoint-initdb.d convention).
-- Phase 0-2 shares a single Postgres cluster with one database per service
-- (see docs/04-DATABASE-SCHEMA.md) — simpler ops at low scale, still fully
-- isolated logically since no service is ever given credentials to another
-- service's database.
CREATE DATABASE atvp_auth;
CREATE DATABASE atvp_user;
CREATE DATABASE atvp_verification;
