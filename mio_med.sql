CREATE DATABASE IF NOT EXISTS mio_med;

USE mio_med;

CREATE USER IF NOT EXISTS 'miomed'@'localhost' IDENTIFIED BY '.7qjSn!47E4I,A9tn2a}6';
GRANT ALL PRIVILEGES ON *.* TO 'miomed'@'localhost';
FLUSH PRIVILEGES;


CREATE TABLE IF NOT EXISTS visite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dottore_email VARCHAR(255) NOT NULL,
    data_richiesta VARCHAR(255) NOT NULL,
    codice_fiscale CHAR(16) NOT NULL,
    stato ENUM('IN_ATTESA','ACCETTATA','RIFIUTATA') NOT NULL DEFAULT 'IN_ATTESA'
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS richieste_dottori (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(255),
    cognome VARCHAR(255),
    specializzazione VARCHAR(255),
    email VARCHAR(255),
    numero_ordine VARCHAR(255),
    provincia VARCHAR(255),
    indirizzo VARCHAR(255),
    documento_name VARCHAR(255),
    documento_data LONGBLOB,
    curriculum_name VARCHAR(255),
    curriculum_data LONGBLOB,
    photo_data LONGBLOB,
    status ENUM('PENDING','APPROVED','REJECTED')
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS referti (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codice_fiscale CHAR(16) NOT NULL,
    file_name VARCHAR(100) NOT NULL,
    content_type VARCHAR(255),
    upload_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    data LONGBLOB,
    file_hash VARCHAR(255)
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS pazienti_dottori (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dottore_email VARCHAR(255) NOT NULL,
    codice_fiscale_paziente CHAR(16) NOT NULL
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS pazienti (
    codice_fiscale CHAR(16) PRIMARY KEY,
    keycloak_id VARCHAR(255) UNIQUE NOT NULL,
    nome VARCHAR(100) NOT NULL,
    cognome VARCHAR(100) NOT NULL,
    data_di_nascita DATE NOT NULL,
    email VARCHAR(255) UNIQUE
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS dottori (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(255) UNIQUE NOT NULL,
    nome VARCHAR(255),
    cognome VARCHAR(255),
    specializzazione VARCHAR(255),
    email VARCHAR(255) UNIQUE,
    numero_ordine VARCHAR(255),
    provincia VARCHAR(255),
    indirizzo VARCHAR(255),
    curriculum_data LONGBLOB,
    curriculum_hash VARCHAR(255),
    photo_data LONGBLOB,
    photo_hash VARCHAR(255)
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE TABLE IF NOT EXISTS dati_clinici (
    codice_fiscale CHAR(16) PRIMARY KEY,
    altezza VARCHAR(50),
    peso VARCHAR(50),
    gruppo_sanguigno VARCHAR(50),
    allergie TEXT,
    farmaci TEXT
) ENGINE=InnoDB 
ENCRYPTION='Y';


CREATE TABLE IF NOT EXISTS audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(255) NOT NULL,
    action_type ENUM('LOGIN','LOGOUT','UPLOAD','DOWNLOAD','CREAZIONE_RECORD','MODIFICA_RECORD','RICHIESTA','CANCELLAZIONE', 'ERROR', 'BACKUP', 'REGISTER', 'RATE_LIMIT_EXCEEDED') NOT NULL,
    table_name VARCHAR(255),          
    record_id BIGINT,                 
    description LONGTEXT,                 
    ip_address VARCHAR(45),           
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB 
ENCRYPTION='Y';

CREATE INDEX idx_audit_user_date ON audit_log(user_email, created_at);
CREATE INDEX idx_audit_table ON audit_log(table_name);