-- Banco de desenvolvimento (scripts/dev-db.sh). Igual aos testes: o app entra com um usuário sem superusuário e sem
-- BYPASSRLS, dono do banco — então o RLS com FORCE vale aqui como em produção.
create role arktall login password 'arktall' nosuperuser nobypassrls;
create database arktall owner arktall;
