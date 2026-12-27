# Dream City Website

Persian responsive Minecraft Java + Bedrock server dashboard with admin login.

## Run
Node.js 20+
```bash
npm install
npm start
```
Open http://localhost:3000. On first run use the admin panel to create the first administrator. Username must be 3-32 English letters/numbers/._- and password at least 10 characters.

## Render deployment
Create a **Web Service** from this repository and set:
- Root Directory: `Dream-City-Website`
- Build Command: `npm install`
- Start Command: `npm start`
- Environment: `SESSION_SECRET` = a long random secret

Important: the JSON database is stored in `data/db.json`. Render's free web services have an ephemeral filesystem, so data may be lost on redeploy/restart. Before using this for real administration, attach persistent storage (paid plan) or migrate the database to a managed database.

## Player names
Java servers may send a sample player list; many disable it. The site displays up to five names only when the server provides them. Standard Bedrock status pings return counts but not a Java-style player sample, so Bedrock player names are shown as unavailable.

Some hosts block status pings; those servers may appear offline from the website host.
