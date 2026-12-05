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


