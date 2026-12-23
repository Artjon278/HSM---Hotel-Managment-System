-- Run once as the postgres superuser. The passwords are for local work only.
-- hms_pronar owns the tables and runs the migrations.
-- hms_app is what the backend uses, so row level security always applies to it.
CREATE ROLE hms_pronar LOGIN PASSWORD 'hms_pronar';
CREATE ROLE hms_app LOGIN PASSWORD 'hms_app';
CREATE DATABASE klientet OWNER hms_pronar;
