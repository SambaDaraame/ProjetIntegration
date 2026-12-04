#!/bin/sh
appel() { for i in 1 2 3 4 5 6; do curl -s http://localhost:8088/virements/solde/CPT1; echo; done; }
echo "== 2 instances"; appel
echo "== panne de comptes-1"; docker compose kill comptes-1; appel
echo "== attente de la mise à jour du registre"; sleep 30; appel
echo "== panne totale"; docker compose kill comptes-2; appel
echo "== redémarrage"; docker compose start comptes-1 comptes-2; sleep 40; appel
