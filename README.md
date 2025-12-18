<p align="center">
  <img src="img/mio_med.png" width="350" />
  &nbsp;&nbsp;&nbsp;&nbsp;
  <img src="img/uniba.png" width="250" />
</p>

# MioMed
MioMed è una piattaforma di telemedicina sviluppata per l’esame di Sicurezza delle Architetture Orientate ai Servizi del corso di Laurea Magistrale in Sicurezza Informatica dell’Università degli Studi di Bari.

# Indice
- [MioMed](#miomed)
  - [Scenario](#scenario)
  - [Stack Tecnologico](#stack-tecnologico)
    - [Framework e Librerie](#framework-e-librerie)
- [Guida alla replicazione](#guida-alla-replicazione)
  - [Download e Configurazione MySQL](#download-e-configurazione-mysql)
  - [Download e Configurazione KeyCloak](#download-e-configurazione-keycloak)
  - [Download e Configurazione HashiCorp Vault](#download-e-configurazione-hashicorp-vault)
  - [Configurazione SSL SpringBoot](#configurazione-ssl-springboot)
  - [(Opzionale) Apertura delle porte e configurazione DDNS](#opzionale-apertura-delle-porte-e-configurazione-ddns)
  - [Configurare Firewall](#configurare-firewall)
  - [Installare e configurare CLAMAV](#installare-e-configurare-clamav)
- [Guida all'avvio di MioMed](#guida-allavvio-di-miomed)
- [Approcci di sicurezza adottati](#approcci-di-sicurezza-adottati)
  - [Autenticazione a due fattori](#autenticazione-a-due-fattori)
  - [Gestione sicura delle credenziali nel backend](#gestione-sicura-delle-credenziali-nel-backend)
  - [Trasmissione sicura dei dati](#trasmissione-sicura-dei-dati)
  - [Protezione dati a riposo](#protezione-dati-a-riposo)
  - [Validazione e integrità dei file](#validazione-e-integrità-dei-file)
  - [Mitigazione degli Attacchi a Livello di Rete](#mitigazione-degli-attacchi-a-livello-di-rete)
  - [Strategie di Sicurezza per la Protezione delle API](#strategie-di-sicurezza-per-la-protezione-delle-api)
  - [Salvataggio/Aggiornamento sicuro Token JWT in Android](#salvataggioaggiornamento-sicuro-token-jwt-in-android)
  - [Sistema di autenticazione e refresh token](#sistema-di-autenticazione-e-refresh-token)
  - [Considerazioni su alcune criticità di sicurezza riscontrate](#considerazioni-su-alcune-criticità-di-sicurezza-riscontrate)
- [Test di Utilizzo](#test-di-utilizzo)
  - [Registrazione del dottore](#registrazione-del-dottore)
  - [Registrazione del paziente e compilazione della cartella clinica](#registrazione-del-paziente-e-compilazione-della-cartella-clinica)
  - [Prenotazione visita e approvazione del dottore](#prenotazione-visita-e-approvazione-del-dottore)
  - [Cambio Password](#cambio-password)
  - [Cancellazione del profilo e diritto all’oblio](#cancellazione-del-profilo-e-diritto-alloblio)
- [Test di Resilienza agli Abusi](#test-di-resilienza-agli-abusi)
  - [Test di vulnerabilità input registrazione paziente](#test-di-vulnerabilità-input-registrazione-paziente)
  - [Test di vulnerabilità input richiesta nuovo dottore](#test-di-vulnerabilità-input-richiesta-nuovo-dottore)
  - [Test di vulnerabilità caricamento documenti sanitari](#test-di-vulnerabilità-caricamento-documenti-sanitari)
  - [Test SQL Injection](#test-sql-injection)
  - [Test attacco DoS SpringBoot/Keycloak](#test-attacco-dos-springbootkeycloak)
  - [Test Rate Limiting API Pubbliche](#test-rate-limiting-api-pubbliche)
## Scenario
La piattaforma permette l'interazione tra due attori principali tramite un'applicazione mobile:
* **Pazienti:** Possono registrarsi, prenotare visite con i medici specialisti e caricare i documenti sanitari.
* **Medici Specialisti:** Possono accedere alle cartelle cliniche elettroniche dei pazienti a loro assegnati, fare upload di documenti sanitari ai vari pazienti, accettare/rifiutare le visite.

## Stack Tecnologico
* **Database:** MySQL
* **Architettura:** API REST

### Framework e Librerie
* **Backend:** Java 21, Spring Boot 3.5.7, Spring Security, Spring Web, Spring Data JPA, Spring Cloud Vault, Apache Tika, Bucket4j e CLAMAV
* **Identity & Access Management (IAM):** Keycloak
* **Protocolli di Sicurezza:** OAuth 2.0, OpenID Connect, JWT Token
* **Client Mobile:** App Android nativa con Material Design, Jetpack Security, Retrofit e OkHttp 
* **Panoramica architetturale**
<p align="center">
  <img src="img/schema.png" width="500">
</p>

# Guida alla replicazione
## Download e Configurazione MySQL
1. Scaricare **MySQL 9.5.0** dal sito ufficiale e procedere con l'installazione.
2. Eseguire i seguenti comandi da terminale: 
```bash
# Assegnare la proprietà dei certificati all'utente _mysql 
sudo bash -c 'chown -R _mysql:_mysql /usr/local/mysql/data/*.pem'
# Verificare la presenza dei certificati
sudo bash -c 'ls -l /usr/local/mysql/data/*.pem'
# Aprire il file di configurazione con nano
sudo nano /etc/my.cnf

# Sostituire il contenuto di my.cnf con il seguente:
[mysqld]
ssl-ca=/usr/local/mysql/data/ca.pem
ssl-cert=/usr/local/mysql/data/server-cert.pem
ssl-key=/usr/local/mysql/data/server-key.pem
require_secure_transport=ON

# Aprire il file di configurazione Keyring Component con nano
sudo nano /usr/local/mysql/lib/plugin/component_keyring_file.cnf
# Sostituire il contenuto con di component_keyring_file.cnf con il seguente:
{
  "path": "/usr/local/mysql/mysql-keyring/keyring",
  "read_only": false
}

# Creazione della cartella mysql-keyring
sudo mkdir -p /usr/local/mysql/mysql-keyring
# Assegnare la proprietà della cartella e dei suoi file all'utente _mysql 
sudo chown -R _mysql:wheel /usr/local/mysql/mysql-keyring/
# Rendere inaccessibile a chiunque tranne all'utente _mysql
sudo chmod 700 /usr/local/mysql/mysql-keyring/

# Aprire il file di configurazione mysqld.my con nano
sudo nano mysqld.my
# Sostituire il contenuto di mysqld.my con il seguente:
{
  "components": "file://component_keyring_file"
}

# Riavviare mysql
sudo /usr/local/mysql/support-files/mysql.server restart

# Entrare in mysql
mysql --host=127.0.0.1 --user=root --ssl-mode=REQUIRED -p

# Verificare caricamento componente keyring
SELECT * FROM performance_schema.keyring_component_status;

# Output corretto
+---------------------+----------------------------------------+
| STATUS_KEY          | STATUS_VALUE                           |
+---------------------+----------------------------------------+
| Component_name      | component_keyring_file                 |
| Author              | Oracle Corporation                     |
| License             | GPL                                    |
| Implementation_name | component_keyring_file                 |
| Version             | 1.0                                    |
| Component_status    | Active                                 |
| Data_file           | /usr/local/mysql/mysql-keyring/keyring |
| Read_only           | No                                     |
+---------------------+----------------------------------------+

# Verificare SSL attivo
status;

# Output corretto
--------------
mysql  Ver 9.5.0 for macos15 on arm64 (MySQL Community Server - GPL)

Connection id:		    250
Current database:	
Current user:		    root@localhost
SSL:			        Cipher in use is TLS_AES_128_GCM_SHA256
Current pager:		    stdout
Using outfile:		    ''
Using delimiter:	    ;
Server version:		    9.5.0 MySQL Community Server - GPL
Protocol version:	    10
Connection:		        127.0.0.1 via TCP/IP
Server characterset:	utf8mb4
Db     characterset:	utf8mb4
Client characterset:	utf8mb4
Conn.  characterset:	utf8mb4
TCP port:		        3306
Binary data as:		    Hexadecimal
Uptime:			        1 day 2 hours 25 min 54 sec

Threads: 12  Questions: 9701  Slow queries: 0  Opens: 1718  Flush tables: 87  Open tables: 34  Queries per second avg: 0.101
--------------
```
3. Crea un file denominato **mio_med.sql** con il contenuto riportato di seguito (in alternativa, puoi utilizzare il file già presente in questo repository):
```sql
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
```
4. Accedere da terminale attraverso il seguente comando **mysql -u root -p** e successivamente utilizzare il comando **SOURCE path/mio_med.sql**.
## Download e Configurazione KeyCloak
1. Scaricare Keycloak Server ZIP dal seguente link: https://www.keycloak.org/downloads
2. Accedere alla cartella KeyCloak da terminale, spostarsi nella directory **bin** e avviare in modalità dev con il seguente comando
```bash
    ./kc.sh start-dev
```
3. Creare un utente amministratore connettendosi al seguente indirizzo: http://localhost:8080/
![](/img/keycloak_1.png)
4. Accedere come amministratore
5. Accedere alla sezione **Manage realms** e successivamente su **Create realms**
![](/img/keycloak_2.png)
6. Accedere alla sezione **Clients** e successivamente cliccare su **Create client**
![](/img/keycloak_3.png)
![](/img/keycloak_4.png)
7. Spegnere Keycloak CMD + C
8. Accedere alla cartella **conf** e creare il certificato con il seguente comando da terminale
```bash
keytool -genkeypair \
  -alias keycloak \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -keystore server.keystore
```
9. Tornare nella directory **bin** e riavviare keycloak con il seguente comando:
```bash
./kc.sh start --https-key-store-file=../conf/server.keystore --https-key-store-password=password --hostname=localhost
```
10. Adesso Keyloack è in https, riaccedere attraverso https://localhost:8443/
11. Cliccare su **Authentication**, successivamente su **Required actions** e attivare le seguenti:
![](/img/keycloak_5.png)
12. Cliccare su **Users** e creare uno user dal nome **admin**, successivamente spostarsi in credentials, impostare una password e configurare autenticazione multifattore. Infine impostare il ruolo admin.
13. Creare un e-mail su gmail e creare un token per app
14. Cliccare su **Realm settings**, spostarsi sulla sezione **Email** e configurare i parametri per l'autenticazione. Ricordati di inserire come password la password ottenuta da google senza utilizzare gli spazi. Infine testa la connessione cliccando su **Test connection**.
![](/img/keycloak_6.png)
15. Cliccare su **Realm settings**, poi selezionare **Security defenses** e infine selezionare **Brute force detection**. Inserire i seguenti parametri:
![](/img/keycloak_7.png)
16. Cliccare su **Realm settings**, poi selezionare **Sessions** e infine inserire i seguenti parametri:
![](/img/keycloak_8.png)
17. Cliccare su **Realm settings**, successivamente **Themes** e selezionare come Email theme il tema personalizzato creato **miomed-email**. Nella cartella del repository di keycloak si trova in themes/miomed-email.
![](/img/keycloak_9.png)
18. Cliccare su **Realm roles**, successivamente crea i tre ruoli **admin**, **paziente** e **dottore**. Clicca su **default-roles-mio_med** e assegna il ruolo **paziente**
![](/img/keycloak_10.png)
## Download e Configurazione HashiCorp Vault
1.	Installa Homebrew: https://brew.sh
2.  Installa il Vault eseguendo il seguente comando da terminale : **brew install vault**
3. Creare una cartella dal nome **Vault**
4. Creare un file denominato **vault-config.hcl** ed inserire il seguente contenuto:
```bash
listener "tcp" {
  address = "127.0.0.1:8200"
  tls_cert_file = "tls/server.crt"
  tls_key_file = "tls/server.key"
}

storage "raft" {
  path = "./data"
  node_id = "node1"
}

disable_mlock = true
ui            = true
cluster_addr  = "https://127.0.0.1:8201"
api_addr      = "https://127.0.0.1:8200"

```
5. Creare le cartelle **data** e **tls** all'interno della directory **Vault**
6. Creare i file **tls_cert_file** e **tls_key_file** nella directory **Vault/tls** attraverso i seguenti comandi:
```bash
cd Vault
openssl genpkey -algorithm RSA -out tls/server.key -pkeyopt rsa_keygen_bits:2048
openssl req -new -key tls/server.key -out tls/server.csr
openssl x509 -req -days 365 -in tls/server.csr -signkey tls/server.key -out tls/server.crt
```
7. Impostare le seguenti variabili d'ambiente in modo permanente:
``` bash
sudo nano  ~/.zshrc
VAULT_ADDR=https://localhost:8200
VAULT_SKIP_VERIFY=true
```
8. Avviare il vault eseguendo il seguente comando all'interno della directory **Vault**:
``` bash
vault server -config=vault-config.hcl
```
9. Adesso aprire un altro terminale ed eseguire il seguente comando e **salvare le chiavi come preferisci in modo sicuro**:
``` bash
vault operator init

Unseal Key 1: kuip8IpagO02W+wEfN4b52jdXfz1Jvajw604ZLIIH8Nd
Unseal Key 2: BABKtwBk0Bx648ao7C58st53VWYSdyUJoLzXr8X9MmBw
Unseal Key 3: /15L8nrTSD6Ev+8ekRBnXr3P6ygWZOVJbuL24IPm/sSA
Unseal Key 4: fAYHdSip8S7CrR+MYZALmJxo5uCG36IUlLk4JvDCa3z9
Unseal Key 5: VoT9po9+Ld/gdvhBNcSY0v3lmwyusLnCJt2+HoodDcFn

Initial Root Token: hvs.GEsONtPF8F2Tw8Is9AuoLhCV
```
10. Connettersi al seguente indirizzo: https://localhost:8200/
11. Inserire **tre unseal key** per effettuare unsale del vault:
![](/img/unsale_1.png)
![](/img/unsale_2.png)
12. Inserire il token di root:
![](/img/token.png)
13. Cliccare sulla voce **Secrets Engines**, poi su **Enable new engine**, scegliere **KV** inserire MioMedSecret nel campo **Path** e infine **Enable engine**
![](/img/create_secret_engine.png)
14. Cliccare su MioMedSecret e creare i segreti cliccando la voce **Create secret**:
![](/img/create_secret_1.png)
![](/img/create_secret_2.png)
![](/img/create_secret_3.png)
![](/img/create_secret_4.png)
![](/img/create_secret_5.png)
![](/img/create_secret_6.png)
15. Tornare sulla schermata del Vault, cliccare sulla voce **Policies**, successivamente su **ACL Policies** e infine su **Create ACL policy**. Inserire nel campo name: **token_policy** e nel campo policy:
```bash
path "MioMedSecret/*" {
capabilities = ["create", "read"]
}
```
16. Aprire il terminale e creare il token con il seguente comando:
```bash
vault token create -policy=token_policy -ttl=720h
```
17. L'amministratore di sistema dovrà rinnovare il token ogni 30 giorni (720h). Quando il token sta per scadere potrà ricrearne uno nuovo (con il comando precedente), oppure potrà rinnovare il precedente/revocare token compromessi:

```bash
# Rinnovare token
vault token renew TOKEN

# Revocare token
vault token revoke TOKEN
```
## Configurazione SSL SpringBoot
1. Andare nella seguente directory **src/main/resources/** ed eseguire il seguente comando da terminale:
```bash
keytool -genkeypair \
  -alias springboot \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -storetype PKCS12 \
  -keystore springboot.p12
```
2. Inserire nell'application.properties le seguenti proprietà:
```bash
server.port=8444 # 8444 perchè keyloak gira su 8443
server.ssl.enabled=true
server.ssl.key-store=classpath:springboot.p12
server.ssl.key-store-password=password
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=springboot
```
3. Inserire la password di questo certificato nel segreto del vault denominato **Keystore** in modo tale che all'avvio del server venga prelevato dal vault

## (Opzionale) Apertura delle porte e configurazione DDNS
1. Impostare un indirizzo statico per il proprio dispositivo:
![](/img/ip_statico.png)
2. Aprire porte del router:
![](/img/port_forwarding.png)
3. Registrarsi su No-IP: https://www.noip.com/it-IT
4. Scaricare ed installare il client sul pc
5. Creare l'hostname:
![](/img/no-ip-hostname.png)
6. Modificare URL di SpringBoot e Keycloak nella classe BackendClient.java:
![](/img/modifica-ddns.png)

## Configurare Firewall
Il metodo migliore per poter rendere resiliente l’applicazione è quello di rilevare il traffico ad un livello inferiore rispetto a quello di applicazione (Layer 7) e successivamente bloccare le minacce tramite un firewall (Layer 3/4). Questo approccio riduce il carico sul server web, fermando i pacchetti malevoli prima che vengano elaborati dai processi applicativi.
Nel contesto specifico, dove il server è ospitato su una macchina macOS, è stato utilizzato il firewall integrato, denominato Packet Filter (PF), che consente di monitorare e filtrare il traffico in ingresso e in uscita con elevate prestazioni.

È stato configurato il firewall attraverso i seguenti passi:
1. Aprire il file di configurazione e incollare il seguente contenuto:
```bash
# Aprire il file pf.conf attraverso nano
sudo nano /etc/pf.conf

# Inserire il seguente contenuto
table <blacklist> persist
block in quick from <blacklist>
```
2. Eseguire i seguenti comandi da terminale:
```bash
# Caricamento nuove regole
sudo pfctl -f /etc/pf.conf  

# Abilitazione del firewall
sudo pfctl -e
```

3. Creare lo script in bash dal nome firewall.sh (oppure scaricare il file presente all'interno di questa repository)
```bash
#!/bin/bash

# Controlla che la tabella 'blacklist' esista
if ! sudo pfctl -t blacklist -T show > /dev/null 2>&1; then
    echo "Errore: La tabella 'blacklist' non esiste. Configura /etc/pf.conf correttamente."
    exit 1
fi

echo "Monitoraggio del traffico sulle porte 8443 e 8444 avviato."

BLACKLIST_FILE=$(mktemp)
sudo pfctl -t blacklist -T show > "$BLACKLIST_FILE"

# Controlla pacchetti in tempo reale
while true; do
    sudo tcpdump -nn -i any 'port 8443 or port 8444' -c 100 2>/dev/null | \
    awk '{print $3}' | \
    cut -d. -f1-4 | \
    sort | \
    uniq -c | \
    awk '$1 > 50 {print $2}' | \
    while read ip; do
        echo "$(date): Rilevato IP sospetto: $ip"

        # Controlla se l'IP è già nella blacklist
        if grep -q "^$ip$" "$BLACKLIST_FILE"; then
            echo "$(date): IP già bloccato: $ip"
        else
            echo "$(date): Bloccando IP: $ip"
            if sudo pfctl -t blacklist -T add $ip; then
                echo "$(date): IP $ip aggiunto alla blacklist con successo."
                # Aggiungi l'IP al file temporaneo
                echo "$ip" >> "$BLACKLIST_FILE"
            else
                echo "$(date): Errore nell'aggiungere IP $ip alla blacklist."
            fi
        fi
    done

    sleep 1
done
```

4. Per poter rimuovere un singolo ip o tutti gli ip bloccati si utilizzano i seguenti comandi:
```bash
# Rimuovere un singolo IP
sudo pfctl -t blacklist -T delete 192.168.1.144

# Rimuovere tutti gli IP 
sudo pfctl -t blacklist -T flush

# Controllare IP all'interno della tabella
sudo pfctl -t blacklist -T show
```
Questo script è progettato per monitorare in tempo reale il traffico sulle porte 8443-8444 e bloccare automaticamente gli indirizzi IP che effettuano un numero elevato di richieste (più di 50) in un breve periodo di tempo. Gli IP sospetti vengono aggiunti alla blacklist, impedendo loro di continuare ad attaccare il server. Lo script deve essere eseguito all’avvio del server.
Questa soluzione è relativamente semplice e di dimensioni contenute, ed è quindi particolarmente adatta per il contesto di questo progetto universitario. **Tuttavia, non è pensata per gestire scenari complessi o ad alta intensità di traffico**

## Installare e configurare CLAMAV
1. Installare clamav da brew: **brew install clamav**
2. Eseguire i seguenti comandi da terminale:
 ```bash
    # Naviga nella directory di clamav
    cd /opt/homebrew/etc/clamav/

    # Crea i file .conf
    cp clamd.conf.sample clamd.conf
    cp freshclam.conf.sample freshclam.conf
  ```
3. Aprire il file **clamd.conf**, cerca la riga Example e commentala #Example. Cerca la riga #TCPSocket 3310 e togli il # per abilitarla. Cerca la riga #TCPAddr localhost e togli il # per abilitarla.
4. Aprire il file **freshclam.conf**, cerca la riga Example e commentala #Example.
5. Esegui da terminale **freshclam -v** per aggiornare le firme dei virus
6. Avvia il demone da terminale con il comando **clamd**

# Guida all'avvio di MioMed
1. Avviare lo script **firewall.sh** da terminale
2. Avviare il demone con il comando **clamd**
3. (Opzionale) Avviare il client No-IP
4. Avviare il Vault ed effettuare unsale:
 ```bash
vault server -config=vault-config.hcl
 ```
5. Avviare Keyloak:
 ```bash
./kc.sh start --https-key-store-file=../conf/server.keystore --https-key-store-password=password --hostname=localhost
 ```
6. Aprire il progetto Spring Boot in IntelliJ/Eclipse e lanciare la classe Main. Verrà chiesto all'amministratore di inserire il token del vault per poter far accedere il backend. L'amministratore avrà a disposizione tre tentativi per poter inserire il token correttamente.
7. Aprire il progetto Android in Android Studio. Scegliere se avviare l'app su un dispositivo fisico o lanciare l'app nell'emulatore

# Approcci di sicurezza adottati

## Autenticazione a due fattori
Per assicurare un accesso sicuro alla piattaforma, il workflow di registrazione è stato strutturato in passaggi sequenziali obbligatori. Dopo aver completato la verifica dell'indirizzo e-mail, l'utente è tenuto ad abilitare l'autenticazione multifattore (MFA) sincronizzando il proprio account con l'app Google Authenticator. In fase di autenticazione, il sistema adotta quindi un approccio a 'doppio controllo': l'accesso viene garantito esclusivamente previa immissione corretta della password personale, seguita dalla convalida del codice dinamico (OTP) a sei cifre. Questa misura impedisce l'accesso al sistema anche nel caso in cui un attaccante entrasse in possesso della password dell'utente

## Gestione sicura delle credenziali nel backend
Per garantire che le credenziali  non vengano mai esposte nel codice sorgente, nei file di configurazione es. application.properties o in semplici variabili d'ambiente, è stata adottata una strategia di Secret Management centralizzato. 
Le credenziali vengono iniettate nell'applicazione esclusivamente a runtime, prelevandole direttamente da HashiCorp Vault. Questo approccio elimina il rischio di "segreti hardcoded" e garantisce che nessuna informazione sensibile risieda in chiaro sul file system del server.
Per elevare ulteriormente il livello di sicurezza, si è scelto di non automatizzare l'autenticazione del server verso il Vault tramite token persistenti su disco. Ogni volta che il server viene avviato o riavviato, è richiesto l'intervento manuale dell'amministratore per inserire il Token di accesso. L'inserimento manuale del token introduce un potenziale vettore di attacco sul terminale dell'amministratore, ovvero, il furto delle credenziali tramite Keylogger. Per mitigare questa specifica vulnerabilità, la postazione di amministrazione ambiente macOS è protetta attivamente tramite ReiKey.

## Trasmissione sicura dei dati 
Tutte le comunicazioni tra il database MySQL, Keycloak, così come quelle tra l’applicazione Android e il backend, avvengono su canali cifrati tramite SSL/TLS. Nel dettaglio, le connessioni utilizzano il protocollo HTTPS per il trasferimento sicuro dei dati, garantendo autenticazione tramite certificati digitali, integrità dei messaggi mediante codici di autenticazione (MAC) e riservatezza grazie alla cifratura simmetrica derivata dall’handshake TLS. Questo approccio protegge le informazioni da intercettazioni, manomissioni e attacchi di tipo man-in-the-middle durante tutto il flusso di comunicazione.

## Protezione dati a riposo

Al fine di garantire i più elevati standard di sicurezza e assicurare la confidenzialità, l'integrità e la disponibilità dei dati sanitari sensibili gestiti dal sistema, è stata implementata una strategia di difesa in profondità che copre l'intero ciclo di vita del dato.

Per quanto concerne la protezione dei dati a riposo (data-at-rest), il livello di persistenza è stato rafforzato attivando la crittografia nativa del database. Nello specifico, l'istanza MySQL utilizza il plugin component_keyring_file (versione 1.0, sviluppato da Oracle Corporation). Tale componente gestisce la cifratura delle tabelle ospitanti i dati sensibili, centralizzando la gestione delle chiavi crittografiche in un percorso di sistema protetto (/usr/local/mysql/mysql-keyring/keyring). Questa misura impedisce l'accesso non autorizzato ai dati grezzi bypassando il motore SQL.

La sicurezza del supporto fisico è ulteriormente garantita a livello di sistema operativo. L'ambiente di hosting, basato su architettura macOS, sfrutta la tecnologia FileVault per la crittografia completa del volume (Full Disk Encryption), mitigando i rischi derivanti dall'accesso fisico diretto alla macchina o dal furto del dispositivo. In ottica di Business Continuity, sono stati predisposti backup periodici del database; tali archivi vengono cifrati utilizzando l'algoritmo AES-256 in modalità GCM (Galois/Counter Mode), uno standard che assicura contemporaneamente la segretezza e l'autenticità del dato archiviato.

## Validazione e integrità dei file
Sul fronte della sicurezza applicativa, particolare rigore è stato applicato alla gestione dei file caricati (immagini e PDF). Un meccanismo di doppia verifica è stato implementato sia sul client Android che sul backend per garantire la massima integrità e prevenzione dalle minacce.
L'applicazione android verifica inizialmente l'estensione del file selezionato dall'utente (ad esempio, .jpg, .png, .pdf) per una validazione rapida e preventiva prima dell'upload. Questo controllo iniziale serve a ridurre il carico sul server e a fornire un feedback immediato all'utente. Questo controllo viene ripetuto e rafforzato anche sul server. 

Oltre alla verifica dell'estensione, il sistema integra la libreria Apache Tika per la validazione rigorosa dei contenuti: questa effettua l'analisi del Magic Number dei file per determinare il reale MIME type, prevenendo l'upload di codice malevolo mascherato da documento legittimo. Contestualmente, i nomi dei file vengono controllati per neutralizzare tentativi di attacco di tipo Path Traversal, che potrebbero mirare a scrivere o leggere file al di fuori delle directory consentite.

E' stato introdotto ClamAV, un motore antivirus open-source standard di settore. L'integrazione di ClamAV è indispensabile poiché la validazione strutturale di Tika non è sufficiente a rilevare minacce attive: un file può essere formalmente corretto (es. un PDF valido) ma contenere al suo interno payload malevoli, macro infette o exploit. ClamAV analizza lo stream di dati confrontandolo con un database aggiornato di firme virali, bloccando l'acquisizione di documenti compromessi prima che vengano persistiti nello storage.

Infine, per preservare l'integrità assoluta dei referti medici, è stato implementato un meccanismo di verifica crittografica basato su hashing. All'atto del salvataggio nel database, viene calcolata e memorizzata l'impronta digitale (hash) del documento PDF. Al momento della richiesta di download da parte dell'utente, l'hash viene ricalcolato e confrontato con quello originale; questa procedura di verifica puntuale è essenziale per scongiurare manipolazioni intercorse e mitigare specifiche vulnerabilità di tipo Time-of-Check to Time-of-Use (TOCTOU), garantendo che il documento visualizzato corrisponda esattamente a quello refertato."

## Mitigazione degli Attacchi a Livello di Rete
Nell'ambito dello sviluppo del sistema, una priorità cruciale è stata l'adozione di rigorose misure di sicurezza e la garanzia di una stabilità operativa continua e resiliente. A tal fine, è stata implementata una robusta strategia di Rate Limiting utilizzando la libreria Bucket4j (versione 8.15.0).

L'interceptor è configurato per essere eseguito prima che la richiesta raggiunga il controller di destinazione, applicando immediatamente la logica di limitazione.

Il meccanismo di Rate Limiting è stato implementato estendendo un RateLimitInterceptor strategico applicato a diversi endpoint critici dell'API. Questa architettura offre i seguenti benefici:
1. **Prevenzione degli Abusi e Mitigazione DoS/DDoS**: Limitando la frequenza delle richieste da parte di singoli client o indirizzi IP, il sistema è efficacemente protetto da attacchi di Denial of Service (DoS) e tentativi di resource exhaustion.
2. **Stabilità e Ottimizzazione delle Risorse**: Assicura che le risorse del backend (come CPU, memoria e connessioni al database) non siano sovraccaricate da traffico eccessivo, garantendo una qualità del servizio (QoS) costante per tutti gli utenti legittimi.
3. **Controllo della Scansione Eccessiva**: Impedisce la scansione aggressiva degli endpoint o la raccolta automatizzata di dati (scraping), mantenendo l'integrità e la riservatezza delle informazioni.

La limitazione è applicata agli endpoint accessibili pubblicamente per mitigare i rischi di attacchi automatizzati e spam:
1. **/users/register**: Protezione contro la creazione massiva di account o attacchi di spam di registrazione.
2. **/doctors/search**: Prevenzione della scansione eccessiva e dell'esaurimento delle risorse del database dei medici.

Gli endpoint che richiedono l'autenticazione dell'utente sono limitati per impedire l'abuso delle risorse legate all'utente e amministrative:
1. **/profile/files/upload**: Limita il burst di caricamenti di file, prevenendo il DoS tramite saturazione dello spazio di archiviazione o della larghezza di banda.
2. **/doctors/referto/upload**: Analoga protezione implementata per la limitazione del caricamento di referti medici.
3. **/admin/documento**: Protezione specifica per endpoint amministrativi critici, essenziale per mantenere l'integrità del sistema.

Il meccanismo di rate limiting adotta un approccio diverso in base allo stato di autenticazione dell’utente:
- **Utente autenticato**: il sistema utilizza lo username (o l’ID utente) come chiave di rate limiting. In questo modo, il limite resta associato all’account e continua ad applicarsi anche se l’utente cambia dispositivo o rete (e quindi indirizzo IP).
- **Utente non autenticato**: il sistema utilizza l’indirizzo IP come riferimento.

Oltre all'implementazione del Rate Limiting (Bucket4j) a livello applicativo (Layer 7), è stato introdotto un meccanismo di Difesa a Strati per contrastare tentativi di attacco Denial of Service (DoS) o Brute Force ad alta intensità, operando direttamente a livello di Firewall (Layer 3/4).

Questo approccio garantisce che il traffico ostile venga scartato prima ancora di impegnare le risorse dell'applicazione sulle porte critiche 8443 e 8444. Il meccanismo è implementato tramite uno script di monitoraggio basato su tcpdump e pfctl (Packet Filter), che esegue un blocco dinamico e automatizzato degli indirizzi IP che superano una soglia di richiesta definita.

## Strategie di Sicurezza per la Protezione delle API
Il rischio di BOLA, ovvero la capacità di un utente di manipolare un identificatore di risorsa per accedere ai dati di un altro utente, è stato gestito in modo rigoroso.
Nel PazienteController, ogni operazione che coinvolge dati sensibili (profilo, dati clinici, gestione dei referti) è strettamente vincolata all'identità dell'utente loggato. L'identità viene recuperata in modo sicuro dal token JWT, prevenendo qualsiasi accesso a dati di terze parti.

Per i dottori, l'accesso alle cartelle cliniche e ai referti è sottoposto a un controllo di associazione esplicita. L'API non si limita a verificare che l'utente sia un "dottore", ma verifica che esista un record nel database che attesti l'autorizzazione di quel specifico dottore ad accedere ai dati di quel specifico paziente.

In endpoint critici come il download dei referti, è stato implementato un meccanismo che esegue la verifica dell'autorizzazione prima di recuperare il payload completo dei dati binari dal database. Questo approccio difensivo limita l'impatto sul sistema in caso di tentativi di indovinare ID sequenziali da parte di un attaccante non autorizzato.

L'utilizzo di un Identity Provider esterno Keycloak e di token JWT gestisce in modo sicuro l'identità dell'utente. Questa scelta mitiga la maggior parte dei rischi legati alla Broken Authentication, delegando la gestione di password, sessioni e multi-factor al sistema esterno.

Sono state utilizzate le annotazioni @PreAuthorize("hasRole('...')") per assicurare che gli endpoint amministrativi o specifici dei dottori non siano accessibili da utenti con privilegi inferiori. 

È stata adottata una strategia di "esposizione minima" per prevenire che l'API invii al client più dati del necessario. Tutti gli endpoint critici (come l'accesso ai dati personali, clinici e la creazione di richieste) utilizzano DTO specifici.

## Salvataggio/Aggiornamento sicuro Token JWT in Android  
Il token di accesso (JWT) non viene mai memorizzato in chiaro. L'applicazione utilizza EncryptedSharedPreferences per cifrare il token prima della persistenza su disco. La crittografia sfrutta l'algoritmo AES-256 GCM e le chiavi crittografiche sono gestite e protette all'interno dell'Android Keystore System (supportato da hardware TEE/Secure Element), garantendo che il token rimanga illeggibile anche in caso di accesso fisico al file system del dispositivo.

Il sistema gestisce la scadenza della sessione in due modalità complementari: un controllo preventivo all'avvio dell'app e un rinnovo reattivo durante il runtime. Quest'ultimo utilizza un OkHttp Authenticator custom che intercetta gli errori 401, rinnova le credenziali tramite Refresh Token in modo trasparente e riesegue le richieste fallite, garantendo un'esperienza fluida senza compromettere la sicurezza.

## Sistema di autenticazione e refresh token
Il sistema MioMed adotta il protocollo OAuth 2.0 per la gestione delle identità e delle autorizzazioni, avvalendosi di Keycloak come Identity Provider (IdP). 
L'integrità del sistema è garantita da una gestione rigorosa dei tempi di validità delle credenziali temporanee:
- **Access Token:** Utilizzato per la validazione di ogni transazione verso le API di backend, ha una validità limitata a 5 minuti.
- **Refresh Token:** Consente l'ottenimento di nuovi Access Token senza richiedere l'intervento dell'utente, garantendo la continuità operativa.

L'architettura di sicurezza del client mobile integra la classe TokenAuthenticator, un componente specializzato basato sull'interfaccia Authenticator di OkHttp, progettato per garantire la persistenza della sessione utente attraverso il rinnovo automatico delle credenziali. Tale meccanismo opera secondo una logica di intercettazione reattiva, minimizzando le interruzioni dell'esperienza utente. Il processo di autenticazione si attiva esclusivamente nel momento in cui il server di backend restituisce un codice di errore HTTP 401 Unauthorized. Questo evento si verifica tipicamente al superamento della validità temporale dell'Access Token, impostata a 5 minuti nelle configurazioni di Keycloak. Il sistema accede alle EncryptedSharedPreferences per recuperare in modo sicuro il Refresh Token memorizzato localmente. Viene effettuata una chiamata sincrona agli endpoint di Keycloak utilizzando il flusso refresh_token per ottenere una nuova coppia di token. In caso di successo, i nuovi parametri (Access e Refresh Token) vengono sovrascritti nell'area protetta della memoria e la richiesta API originale viene ripetuta con le credenziali aggiornate. Qualora il Refresh Token risulti a sua volta scaduto, superando ad esempio il limite di 30 minuti di inattività (SSO Session Idle) o le 12 ore totali (SSO Session Max), l'applicazione esegue il metodo forceLogout().
## Considerazioni su alcune criticità di sicurezza riscontrate
1. Una delle sfide principali nello sviluppo sicuro su piattaforma Android e Spring Boot riguarda la gestione dei dati sensibili in memoria (RAM). Tuttavia, l'ecosistema moderno di Java e Android presenta vincoli architetturali.
Le API di Android (es. EditText.getText().toString()) restituiscono obbligatoriamente oggetti String.
Le librerie di rete (Retrofit/OkHttp) e di serializzazione (Gson/Jackson) richiedono String per elaborare le richieste JSON.
Il framework Spring Boot gestisce i DTO in ingresso utilizzando Stringhe. Poiché le Stringhe in Java sono immutabili, una volta create rimangono nello Heap fino al passaggio del Garbage Collector, esponendo un teorico rischio di **Memory Dump** se un attaccante ottenesse accesso fisico o root al dispositivo.

2. Sebbene Keycloak rappresenti uno standard robusto per la gestione dell'identità (IAM), la sua architettura è progettata per proteggere l'accesso logico agli account, non l'infrastruttura di rete sottostante. Questa distinzione è critica poichè attaccanti e bot possono sfruttare il protocollo HTTP generando un elevato volume di richieste "lente" (Low and Slow attacks) che, simulando un traffico legittimo a bassa frequenza, riescono a eludere i firewall tradizionali (Packet Filtering) pur continuando a consumare risorse server nel tentativo di indovinare credenziali valide. L'analisi dei log dell'Identity Provider ha confermato questa vulnerabilità, evidenziando tentativi di User Enumeration e Brute Force (tracciati come eventi LOGIN_ERROR con causale user_not_found). Per contrastare il fenomeno sugli account legittimi, è stato attivato il modulo nativo di Brute Force Detection di Keycloak con una policy restrittiva (blocco dell'utenza per 15 minuti dopo 5 tentativi falliti). Tuttavia, è emerso un limite strutturale, tale protezione si attiva esclusivamente su utenti realmente censiti nel database. I tentativi di intrusione verso nomi utente inesistenti non innescano alcun blocco applicativo, lasciando il sistema esposto a scansioni continue. Di conseguenza, per garantire la resilienza dell'infrastruttura in ambiente di produzione e filtrare il traffico malevolo a monte dell'Application Server, è stata identificata come necessaria l'implementazione di un **Web Application Firewall (WAF)**.

# Test di Utilizzo
## Registrazione del dottore
1. Una volta aperta l'app, il dottore dovrà clicca su **Sei un nuovo medico? Clicca qui**

<p align="center">
  <img src="img/registrazione_dottore_1.png" width="200">
</p>

2. Il dottore completa la richiesta inserendo tutte le informazioni necessarie, quindi clicca su **Invia Richiesta**

<table align="center">
  <tr>
    <td><img src="img/registrazione_dottore_2.png" width="200"></td>
    <td><img src="img/registrazione_dottore_3.png" width="200"></td>
    <td><img src="img/registrazione_dottore_4.png" width="200"></td>
  </tr>
</table>

3. L’admin deve effettuare il login per accettare o rifiutare la richiesta. Potrà inoltre verificare l’appartenenza del dottore all’ordine, controllare i documenti e il curriculum.

<p align="center">
  <img src="img/registrazione_dottore_5.png" width="200">
</p>

4. Una volta approvata la richiesta, il dottore riceverà via email l’esito. In caso di approvazione, verrà inviata la seguente email:
<p align="center">
  <img src="img/email_approvata.png" width="600">
</p>

5. Il dottore cliccando su **ATTIVA ACCOUNT** verrà reindirizzato su keycloak per effettuare i seguenti passaggi:
<p align="center">
  <img src="img/passaggi_dottore_1.png" width="600">
</p>
<p align="center">
  <img src="img/passaggi_dottore_2.png" width="600">
</p>
<p align="center">
  <img src="img/passaggi_dottore_3.png" width="600">
</p>
<p align="center">
  <img src="img/passaggi_dottore_4.png" width="600">
</p>
<p align="center">
  <img src="img/passaggi_dottore_5.png" width="600">
</p>

6. L'account del dottore è stato Attivato, può procedere al login:
<table align="center">
  <tr>
    <td><img src="img/login_dottore_1.png" width="200"></td>
    <td><img src="img/login_dottore_2.png" width="200"></td>
  </tr>
</table>

<br>
<br>

## Registrazione del paziente e compilazione della cartella clinica
1. Una volta aperta l'app, il paziente dovrà clicca su **Non hai un account? Registrati**
    <p align="center">
    <img src="img/registrazione_paziente_1.png" width="200">
    </p>
2. Il paziente completa la richiesta inserendo tutte le informazioni necessarie, quindi clicca su **Registrati**
<table align="center">
  <tr>
    <td><img src="img/registrazione_paziente_2.png" width="200"></td>
    <td><img src="img/registrazione_paziente_3.png" width="200"></td>
  </tr>
</table>

3. Il paziente riceverà una email per poter attivare il suo account e dovrà eseguire i seguenti passaggi:

<p align="center">
    <img src="img/registrazione_paziente_4.png" width="550">
</p>
<p align="center">
    <img src="img/registrazione_paziente_5.png" width="600">
</p>
<p align="center">
    <img src="img/registrazione_paziente_6.png" width="600">
</p>
<p align="center">
    <img src="img/registrazione_paziente_7.png" width="600">
</p>


4. L'account del paziente è stato attivato, può procedere al login:
<table align="center">
  <tr>
    <td><img src="img/login_paziente_1.png" width="200"></td>
    <td><img src="img/login_paziente_2.png" width="200"></td>
  </tr>
</table>

5. Il paziente dovrà compilare e inserire i documenti sanitari nella sezione cartella clinica:

<table align="center">
  <tr>
    <td><img src="img/cartella_clinica_1.png" width="200"></td>
    <td><img src="img/cartella_clinica_2.png" width="200"></td>
    <td><img src="img/cartella_clinica_3.png" width="200"></td>
  </tr>
</table>

## Prenotazione visita e approvazione del dottore
1. Il paziente cercherà lo specialista di suo interesse, potrà cliccare sulle varie specializzazioni oppure cercare attraverso il nome:

<table align="center">
  <tr>
    <td><img src="img/login_paziente_2.png" width="200"></td>
    <td><img src="img/ricerca_dottore.png" width="200"></td>
  </tr>
</table>

2. Il paziente può visualizzare le informazioni del dottore e scaricare il suo curriculum. Successivamente, ha la possibilità di richiedere una visita.

<table align="center">
  <tr>
    <td><img src="img/richiesta_visita_1.png" width="200"></td>
    <td><img src="img/richiesta_visita_2.png" width="200"></td>
    <td><img src="img/richiesta_visita_3.png" width="200"></td>
  </tr>
</table>

3. Il dottore può scegliere se accettare o rifiutare la visita. Solo in caso di accettazione potrà accedere alla cartella clinica del paziente, consultare i dati/documenti sanitari e caricare i propri referti.

<table align="center">
  <tr>
    <td><img src="img/accetta_visita_dottore.png" width="200"></td>
    <td><img src="img/cartella_clinica_dottore_1.png" width="200"></td>
    <td><img src="img/cartella_clinica_dottore_2.png" width="200"></td>
    <td><img src="img/cartella_clinica_dottore_3.png" width="200"></td>
  </tr>
</table>

4. Una volta che il dottore avrà accettato o rifiutato la visita, il paziente riceverà via email l’esito. Potrà anche verificare l'esito sull'app.

<table align="center">
  <tr>
    <td><img src="img/email_accettazione_visita.jpg" height=200, width="500" ></td>
    <td><img src="img/app_accettazione_visita.png" width="200" ></td>
  </tr>
</table>

<br>
<br>

## Cambio Password
1. Sia i dottori che i pazienti possono cambiare la password accedendo alla sezione **Profilo** e selezionando **Cambia password**. 

<table align="center">
  <tr>
    <td><img src="img/cambio_password_1.png" width="200"></td>
    <td><img src="img/cambio_password_2.png" width="200"></td>
  </tr>
</table>

2. Verrà inviata un’email per completare la modifica attraverso keyloak.
<p align="center">
    <img src="img/cambio_password_3.png" width="550">
</p>
<p align="center">
    <img src="img/cambio_password_4.png" width="550">
</p>
<p align="center">
    <img src="img/cambio_password_5.png" width="550">
</p>
<p align="center">
    <img src="img/cambio_password_6.png" width="550">
</p>

## Cancellazione del profilo e diritto all’oblio
Sia i dottori che i pazienti possono cancellare il proprio profilo accedendo alla sezione **Profilo** e selezionando **Elimina Account Definitivamente**. In tal caso verranno rimossi **TUTTI** i dati associati al dottore o al paziente.

<table align="center">
  <tr>
    <td><img src="img/cambio_password_1.png" width="200"></td>
    <td><img src="img/eliminazione_account_1.png" width="200"></td>
    <td><img src="img/eliminazione_account_2.png" width="200"></td>
  </tr>
</table>

<br>
<br>

# Test di Resilienza agli Abusi

## Test di vulnerabilità input registrazione paziente
1. Test di registrazione con nome, cognome e data di nascita non conforme al codice fiscale inserito:

<table align="center">
  <tr>
    <td><img src="img/test_abuso_2.png" width="200"></td>
    <td><img src="img/test_abuso_3.png" width="200"></td>
    <td><img src="img/test_abuso_4.png" width="200"></td>
  </tr>
</table>

2. Test di registrazione utente con campi vuoti:
<p align="center">
    <img src="img/test_abuso_1.png" width="200">
</p>

3. Test di registrazione con email non valida:
<p align="center">
    <img src="img/test_abuso_5.png" width="200">
</p>

4. Test di registrazione con password debole:
<p align="center">
    <img src="img/test_abuso_6.png" width="200">
</p>

5. Test di registrazione con campo **Conferma Password** diverso da **Password**:
<p align="center">
    <img src="img/test_abuso_7.png" width="200">
</p>

## Test di vulnerabilità input richiesta nuovo dottore
1. Test di registrazione utente con campi vuoti:
<p align="center">
    <img src="img/test_abuso_8.png" width="200">
</p>

2. Test di registrazione con email non valida:
<p align="center">
    <img src="img/test_abuso_10.png" width="200">
</p>

3. Test di registrazione con campo provincia invalido:
<p align="center">
    <img src="img/test_abuso_11.png" width="200">
</p>

4. Durante il caricamento dei file, su Android è possibile selezionare solo quelli con le estensioni consentite (come PDF, PNG o JPG), quindi il sistema permette di caricare soltanto file di quei tipi specifici. Falsifichiamo un file pdf e un file png cambiando l'estensione:

<table align="center">
  <tr>
    <td><img src="img/test_abuso_12.png" width="200"></td>
    <td><img src="img/test_abuso_13.png" width="200"></td>
    <td><img src="img/test_abuso_14.png" width="200"></td>
  </tr>
</table>

5. Ora proviamo a caricare un pdf infetto creato con Kali Linux:
<p align="center">
    <img src="img/test_abuso_15.png" width="200">
</p>

## Test di vulnerabilità caricamento documenti sanitari
1. Falsifichiamo un file pdf cambiando l'estensione:
<p align="center">
    <img src="img/test_abuso_16.png" width="200">
</p>

2. Ora proviamo a caricare un pdf infetto creato con Kali Linux:
<p align="center">
    <img src="img/test_abuso_17.png" width="200">
</p>

## Test SQL Injection
Per validare la sicurezza del modulo di ricerca è stato simulato un attacco di tipo SQL Injection:
<p align="center">
    <img src="img/sql_inj.png" width="200">
</p>

## Test attacco DoS SpringBoot/Keycloak
La resilienza dell'infrastruttura server è stata verificata mediante l'impiego del tool **hping3**. È doveroso precisare che l'intera procedura è stata condotta all'interno di un ambiente di rete locale controllato e isolato.
<p align="center">
    <img src="img/dos_1.png" width="600">
</p>
<p align="center">
    <img src="img/dos_2.png" width="600">
</p>

## Test Rate Limiting API Pubbliche
Con questo test si intende verificare la robustezza e la sicurezza degli endpoint pubblici rispetto a possibili abusi, spam e attacchi DDoS. L’obiettivo è accertarsi che il server blocchi correttamente le richieste che superano la soglia prevista e che il servizio venga ripristinato regolarmente.
1. Test **/users/register** tramite **FFUF**
<p align="center">
    <img src="img/test_api_1.png"" width="600">
</p>

2. Test **/doctor/request** tramite script python
```python    
import requests
import urllib3

urllib3.disable_warnings(urllib3.exceptions.InsecureRequestWarning)

URL = "https://192.168.1.184:8444/doctors/request"

print(f"--- Inizio Test Rate Limiting su {URL} ---")

files_payload = {
    'documento': ('doc.pdf', b'%PDF-1.4 fake content', 'application/pdf'),
    'curriculum': ('cv.pdf', b'%PDF-1.4 fake cv', 'application/pdf'),
    'photo': ('photo.jpg', b'\xFF\xD8\xFF fake image', 'image/jpeg')
}

for i in range(1, 16):
    email_valida = f"dottore{i}@ospedale.it"
    
    payload = {
        'nome': 'Mario',
        'cognome': 'Rossi',
        'specializzazione': 'Cardiologia',
        'email': email_valida,
        'numeroOrdine': f'{1000 + i}',
        'provincia': 'MI',
        'indirizzo': 'Via Roma 10'
    }

    try:
        response = requests.post(URL, data=payload, files=files_payload, verify=False)
        
        status = response.status_code
        
        if status == 429:
            print(f"Req {i}: \033[91mBLOCCATA (429)\033[0m - Rate Limit OK!")
        elif status == 200 or status == 201:
            print(f"Req {i}: \033[92mSUCCESSO ({status})\033[0m")
        elif status == 500 or status == 400:
            print(f"Req {i}: \033[93mERRORE ({status})\033[0m - {response.text}")
        else:
            print(f"Req {i}: STATUS {status}")
            
    except Exception as e:
        print(f"Req {i}: ERRORE CONNESSIONE - {e}")

print("--- Test Finito ---")
```
<p align="center">
    <img src="img/test_api_2.png" width="500">
</p>