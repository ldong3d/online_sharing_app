-- mywebdb database for the "dev" profile; same tables as database.ddl. Runs on every new connection.
create table if not exists user_folder (
  user_name varchar(255) not null,
  folder_path varchar(255) not null,
  folder_name varchar(255) not null,
  folder_share varchar(255) default 'no',
  modify_date timestamp,
  primary key (user_name, folder_path, folder_name)
);
create table if not exists user_file (
  user_name varchar(255) not null,
  folder_path varchar(255) not null,
  file_name varchar(255) not null,
  file_size varchar(255),
  file_share varchar(255) default 'no',
  modify_date timestamp,
  file longblob not null,
  file_small blob,
  file_big mediumblob,
  primary key (user_name, folder_path, file_name)
);
create table if not exists user_blog (
  user_name varchar(255) not null,
  post_topic varchar(255) not null,
  post_date timestamp not null,
  modify_date timestamp,
  post_text text,
  primary key (user_name, post_topic)
);
create table if not exists user_folder_grant (
  owner_name varchar(255) not null,
  folder_path varchar(255) not null,
  shared_with varchar(255) not null,
  share_date timestamp,
  primary key (owner_name, folder_path, shared_with)
);
create table if not exists user_blog_grant (
  owner_name varchar(255) not null,
  shared_with varchar(255) not null,
  share_date timestamp,
  primary key (owner_name, shared_with)
);
