-- Un libro può avere più autori, separati da una virgola: la colonna diventa authors.
alter table book rename column author to authors;
alter table book alter column authors type varchar(400);
