-- Un libro può avere più autori, separati da una virgola: la colonna nuova è authors.
-- Espandere: authors arriva accanto ad author. La versione precedente di api legge e scrive ancora
-- author, e durante un rilascio le 2 versioni sono in esecuzione insieme. author resta not null:
-- prima di smettere di scriverla, una migrazione successiva copia di nuovo i dati e toglie not null.
-- Solo dopo, quando nessun pod usa più author, un'altra migrazione la toglie (contrarre).
alter table book add column authors varchar(400);
update book set authors = author;
