-- Profile photos live in object storage; the row keeps only the object's key.
alter table users add column avatar_key varchar(200);
