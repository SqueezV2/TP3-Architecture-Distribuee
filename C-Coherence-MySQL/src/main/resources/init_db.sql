-- 3.1 Création des deux bases MySQL
CREATE DATABASE tp3_replica_A;
CREATE DATABASE tp3_replica_B;

-- 3.2 & 3.3 Configuration de la réplique A
USE tp3_replica_A;
CREATE TABLE user_profile (
                              id INT PRIMARY KEY,
                              name VARCHAR(100),
                              email VARCHAR(100),
                              version INT DEFAULT 0
);
INSERT INTO user_profile(id, name, email, version)
VALUES (1, 'Alice', 'alice@mail.com', 1);

-- 3.2 & 3.3 Configuration de la réplique B
USE tp3_replica_B;
CREATE TABLE user_profile (
                              id INT PRIMARY KEY,
                              name VARCHAR(100),
                              email VARCHAR(100),
                              version INT DEFAULT 0
);
INSERT INTO user_profile(id, name, email, version)
VALUES (1, 'Alice', 'alice@mail.com', 1);