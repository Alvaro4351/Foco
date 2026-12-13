// Crea las dos credenciales de n8n a partir de la clave de Firebase y del .env.
// Lo ejecuta setup.sh dentro del contenedor; las credenciales quedan cifradas en la base de datos de n8n.
const fs = require('node:fs');

const keyFile = process.env.FIREBASE_KEY_FILE || '/secrets/firebase-service-account.json';
if (!fs.existsSync(keyFile)) {
  console.error(`Falta la clave de Firebase en ${keyFile} (mira automation/secrets/README.md)`);
  process.exit(1);
}
const key = JSON.parse(fs.readFileSync(keyFile, 'utf8'));
const port = Number(process.env.SMTP_PORT || 465);

const credentials = [
  {
    id: 'FocoFirebaseCred',
    name: 'Foco · Firebase (cuenta de servicio)',
    type: 'googleApi',
    data: {
      email: key.client_email,
      privateKey: key.private_key,
      inpersonate: false,
      httpNode: true, // para usarla desde los nodos HTTP Request
      scopes: 'https://www.googleapis.com/auth/datastore',
    },
  },
  {
    id: 'FocoCorreoSmtp01',
    name: 'Foco · Correo (SMTP)',
    type: 'smtp',
    data: {
      user: process.env.SMTP_USER || '',
      password: process.env.SMTP_PASSWORD || '',
      host: process.env.SMTP_HOST || 'smtp.gmail.com',
      port,
      secure: port === 465,
    },
  },
];

process.stdout.write(JSON.stringify(credentials, null, 2));
