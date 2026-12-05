-- authority database for the "dev" profile; same tables as database.ddl. Runs on every new connection.
create table if not exists users (
  user_name varchar(255) not null primary key,
  user_pass varchar(255) not null,
  email varchar(255) not null,
  firstname varchar(255) not null,
  lastname varchar(255) not null,
  login_time timestamp
);
create table if not exists user_roles (
  user_name varchar(255),
  role_name varchar(255)
);
create table if not exists roles (
  role_name varchar(255)
);
-- demo / demo; stored as plain text like old accounts, so the first login re-hashes it with BCrypt
merge into users (user_name, user_pass, email, firstname, lastname)
  key (user_name) select 'demo', 'demo', 'demo@example.com', 'Demo', 'User' where not exists (select 1 from users where user_name = 'demo');
merge into user_roles (user_name, role_name)
  key (user_name, role_name) values ('demo', 'tomcat');
