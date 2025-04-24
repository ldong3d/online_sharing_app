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
login_time varchar(255)

);

CREATE DATABASE mywebdb;

use mywebdb;

create table user_folder (

user_name varchar(255),
folder_path varchar(255),
folder_name varchar(255),
modify_date varchar(255)

);

create table user_file (
user_name varchar(255),
foler_path varchar(255),
file_name varchar(255),
file_size varchar(255),
modify_date varchar(255),
file blob,
file_small blob,
file_big blob
);

show tables;

select * from roles;

select * from users;

select * from user_roles;

select * from roles;

select * from user_folder;