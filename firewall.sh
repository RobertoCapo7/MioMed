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