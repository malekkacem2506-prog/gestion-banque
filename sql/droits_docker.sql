-- Utilisé uniquement par docker-compose : donne à banque_user les droits sur la base banque_db
-- (créée par creation_base.sql APRÈS la création de l'utilisateur par l'image MySQL).
GRANT ALL PRIVILEGES ON banque_db.* TO 'banque_user'@'%';
FLUSH PRIVILEGES;
