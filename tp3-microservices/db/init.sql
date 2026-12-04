create table compte (numero varchar(20) primary key, solde numeric(15,2) not null check (solde >= 0));
insert into compte values ('CPT1', 5000.00), ('CPT2', 1500.00);
