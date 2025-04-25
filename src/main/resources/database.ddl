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
user_name varchar(255),
user_pass varchar(255),
email varchar(255),
firstname varchar(255),
lastname varchar(255),
login_time timestamp

);

CREATE DATABASE mywebdb;

use mywebdb;

create table user_folder (

user_name varchar(255) not null,
folder_path varchar(255) not null,
folder_name varchar(255) not null,
modify_date timestamp, 
primary key(user_name, folder_path)

);

create table user_file (
user_name varchar(255) not null,
folder_path varchar(255) not null,
file_name varchar(255) not null,
file_size varchar(255),
modify_date timestamp,
file blob,
file_small blob,
file_big blob,
primary key (user_name,folder_path,file_name)
);

show tables;

select * from roles;

select * from users;

select * from user_roles;

select * from roles;

select * from user_folder;