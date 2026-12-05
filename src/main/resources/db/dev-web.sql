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
create table if not exists user_board (
  board_id bigint not null auto_increment,
  owner_name varchar(255) not null,
  title varchar(255) not null,
  create_date timestamp,
  modify_date timestamp,
  primary key (board_id)
);
create table if not exists board_column (
  column_id bigint not null auto_increment,
  board_id bigint not null,
  name varchar(100) not null,
  position int not null,
  primary key (column_id)
);
create table if not exists board_property (
  property_id bigint not null auto_increment,
  board_id bigint not null,
  name varchar(100) not null,
  kind varchar(10) not null,
  position int not null,
  primary key (property_id)
);
create table if not exists board_card (
  card_id bigint not null auto_increment,
  board_id bigint not null,
  column_id bigint not null,
  title varchar(255) not null,
  position int not null,
  modify_date timestamp,
  primary key (card_id)
);
create table if not exists board_value (
  card_id bigint not null,
  property_id bigint not null,
  text_value varchar(4000),
  number_value decimal(19,4),
  primary key (card_id, property_id)
);
create table if not exists board_grant (
  board_id bigint not null,
  shared_with varchar(255) not null,
  can_edit boolean not null,
  share_date timestamp,
  primary key (board_id, shared_with)
);
create index if not exists user_board_owner on user_board (owner_name);
create index if not exists board_column_board on board_column (board_id);
create index if not exists board_property_board on board_property (board_id);
create index if not exists board_card_board on board_card (board_id);
create index if not exists board_grant_user on board_grant (shared_with);
create table if not exists friend_group (
  group_id bigint not null auto_increment,
  owner_name varchar(255) not null,
  name varchar(100) not null,
  create_date timestamp,
  primary key (group_id)
);
create table if not exists friend_group_member (
  group_id bigint not null,
  member_name varchar(255) not null,
  add_date timestamp,
  primary key (group_id, member_name)
);
create table if not exists user_folder_group_grant (
  owner_name varchar(255) not null,
  folder_path varchar(255) not null,
  group_id bigint not null,
  share_date timestamp,
  primary key (owner_name, folder_path, group_id)
);
create table if not exists user_blog_group_grant (
  owner_name varchar(255) not null,
  group_id bigint not null,
  share_date timestamp,
  primary key (owner_name, group_id)
);
create index if not exists friend_group_owner on friend_group (owner_name);
create index if not exists friend_group_member_name on friend_group_member (member_name);
create index if not exists user_folder_group_grant_group on user_folder_group_grant (group_id);
create index if not exists user_blog_group_grant_group on user_blog_group_grant (group_id);
create table if not exists user_event (
  event_id bigint not null auto_increment,
  organizer varchar(255) not null,
  title varchar(255) not null,
  place varchar(255),
  notes varchar(4000),
  start_time timestamp not null,
  end_time timestamp not null,
  status varchar(10) not null,
  create_date timestamp,
  modify_date timestamp,
  primary key (event_id)
);
create table if not exists event_invite (
  event_id bigint not null,
  invitee varchar(255) not null,
  status varchar(10) not null,
  reply_date timestamp,
  primary key (event_id, invitee)
);
create index if not exists user_event_organizer on user_event (organizer);
create index if not exists event_invite_invitee on event_invite (invitee);
