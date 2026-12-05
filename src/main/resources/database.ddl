# finially got the upload working, remember to use local system account when running mysql server, default is network service account, 
# which will cause load_file() function stop working because the file copied to webtemp folder is full accessible only to local system account or which account
# is running the tomcat server or eclipse.
# also the file column in user_file table need to be longblob type, otherwise it can only accept 100k file size for blob type
# also need to update C:\ProgramData\MySQL\MySQL Server 8.0\my.ini to setup the secure_file_priv to c:\webtemp to get load_file() function working

show databases;

CREATE DATABASE authority;

use authority;

create table roles (
role_name varchar(255)
);

create table user_roles (
user_name varchar(255),
role_name varchar(255)
);

create table users (
user_name varchar(255) not null,
user_pass varchar(255) not null,
email varchar(255) not null,
firstname varchar(255) not null,
lastname varchar(255) not null,
login_time timestamp,

primary key (user_name)

);

show tables;

CREATE DATABASE mywebdb;

use mywebdb;

drop table user_folder;

create table user_folder (

user_name varchar(255) not null,
folder_path varchar(255) not null,
folder_name varchar(255) not null,
folder_share varchar(255) default 'no',
modify_date timestamp, 
primary key(user_name, folder_path, folder_name)

);

drop table user_file;

create table user_file (
user_name varchar(255) not null,
folder_path varchar(255) not null,
file_name varchar(255) not null,
file_size varchar(255),
file_share varchar(255) default 'no',
modify_date timestamp,
file longblob not null,
file_small blob,
file_big mediumblob,
primary key (user_name,folder_path,file_name)
);

create table user_blog (

user_name varchar(255) not null,
post_topic varchar(255) not null,
post_date timestamp not null,
modify_date timestamp,
post_text text,

primary key (user_name, post_topic)

);

# folders shared with other users ("Share With User" on the home page); added December 2026.
# folder_path is the full path of the shared folder, e.g. home/docs; access covers everything inside it.
create table user_folder_grant (

owner_name varchar(255) not null,
folder_path varchar(255) not null,
shared_with varchar(255) not null,
share_date timestamp,

primary key (owner_name, folder_path, shared_with)

);

# blogs shared with other users ("Share My Blog" on the blog page); added December 2026.
create table user_blog_grant (

owner_name varchar(255) not null,
shared_with varchar(255) not null,
share_date timestamp,

primary key (owner_name, shared_with)

);

show tables;

select * from roles;

select * from users;

select * from user_roles;

select * from roles;

select * from user_folder;

SHOW VARIABLES LIKE "secure_file_priv";

# project boards (Boards on the home page): Kanban columns of cards, with the owner's own
# text and number properties; shared with other users to view or to edit. Added December 2026.
create table user_board (

board_id bigint not null auto_increment,
owner_name varchar(255) not null,
title varchar(255) not null,
create_date timestamp,
modify_date timestamp,
primary key (board_id)

);

create table board_column (

column_id bigint not null auto_increment,
board_id bigint not null,
name varchar(100) not null,
position int not null,
primary key (column_id)

);

create table board_property (

property_id bigint not null auto_increment,
board_id bigint not null,
name varchar(100) not null,
kind varchar(10) not null,
position int not null,
primary key (property_id)

);

create table board_card (

card_id bigint not null auto_increment,
board_id bigint not null,
column_id bigint not null,
title varchar(255) not null,
position int not null,
modify_date timestamp,
primary key (card_id)

);

create table board_value (

card_id bigint not null,
property_id bigint not null,
text_value varchar(4000),
number_value decimal(19,4),
primary key (card_id, property_id)

);

create table board_grant (

board_id bigint not null,
shared_with varchar(255) not null,
can_edit boolean not null,
share_date timestamp,
primary key (board_id, shared_with)

);

create index user_board_owner on user_board (owner_name);
create index board_column_board on board_column (board_id);
create index board_property_board on board_property (board_id);
create index board_card_board on board_card (board_id);
create index board_grant_user on board_grant (shared_with);

# groups of friends (My Friends on the home page); a folder or the blog shared with a group
# is shared with everyone in it at the time. Added December 2026.
create table friend_group (

group_id bigint not null auto_increment,
owner_name varchar(255) not null,
name varchar(100) not null,
create_date timestamp,
primary key (group_id)

);

create table friend_group_member (

group_id bigint not null,
member_name varchar(255) not null,
add_date timestamp,
primary key (group_id, member_name)

);

create table user_folder_group_grant (

owner_name varchar(255) not null,
folder_path varchar(255) not null,
group_id bigint not null,
share_date timestamp,
primary key (owner_name, folder_path, group_id)

);

create table user_blog_group_grant (

owner_name varchar(255) not null,
group_id bigint not null,
share_date timestamp,
primary key (owner_name, group_id)

);

create index friend_group_owner on friend_group (owner_name);
create index friend_group_member_name on friend_group_member (member_name);
create index user_folder_group_grant_group on user_folder_group_grant (group_id);
create index user_blog_group_grant_group on user_blog_group_grant (group_id);

# events and meetings (My Events): booked by an organizer, who invites other users; each
# invitee confirms or declines. status: booked or cancelled (event); waiting, confirmed or
# declined (invite). Added December 2026.
create table user_event (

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

create table event_invite (

event_id bigint not null,
invitee varchar(255) not null,
status varchar(10) not null,
reply_date timestamp,
primary key (event_id, invitee)

);

create index user_event_organizer on user_event (organizer);
create index event_invite_invitee on event_invite (invitee);
