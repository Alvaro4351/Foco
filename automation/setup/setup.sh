#!/bin/sh
# Instala en n8n las credenciales y los workflows de Foco. Se puede repetir sin problema.
# Uso (desde automation/):  docker compose exec n8n sh /foco/setup/setup.sh
set -e

echo "1/3 Credenciales (Firebase y correo)..."
node /foco/setup/make-credentials.js > /tmp/foco-credentials.json
n8n import:credentials --input=/tmp/foco-credentials.json
rm -f /tmp/foco-credentials.json

echo "2/3 Workflows..."
n8n import:workflow --separate --input=/foco/workflows

echo "3/3 Activando (el subworkflow tiene que ir el primero)..."
for id in FocoCampusUnUsr1 FocoCampusWebhk1 FocoCampusCada3h FocoResumenDiari; do
  n8n publish:workflow --id="$id"
done

echo ""
echo "Listo. Reinicia n8n para que lo cargue todo:  docker compose restart"
