# WebContext - API de Scraping Web Gratuite

Un projet scolaire pour apprendre Scala et créer une alternative gratuite aux APIs payantes de recherche internet.

## Objectif

WebContext est une API HTTP qui permet de rechercher des informations sur le web et d'extraire leur contenu en format Markdown. C'est une solution gratuite et sans limites qui pourrait être intégrée dans des outils comme MCP Cursor ou VSCode dans le futur.

## Technologies

- **Scala 3.3.1** - Langage de programmation
- **ZIO HTTP** - Framework web fonctionnel
- **Scala Scraper** - Extraction de contenu web
- **Docker** - Containerisation
- **OpenSerp** - API de recherche DuckDuckGo

## Installation et Lancement

### Option 1 : Docker Compose (Recommandé)

**Linux:**
```bash
docker compose up --build
```

**Windows:**
```bash
docker-compose up --build
```

L'API sera accessible sur `http://localhost:8080`

### Option 2 : Deux Terminaux Séparés

**Terminal 1 - OpenSerp:**
```bash
docker run -p 127.0.0.1:7000:7000 -it karust/openserp serve -a 0.0.0.0 -p 7000
```

**Terminal 2 - WebContext:**
```bash
sbt run
```

## Tests

### Interface Web

Ouvrez le fichier de test dans votre navigateur:

**Linux:**
```bash
firefox test_api.html
```

**Windows:**
```bash
start test_api.html
```

Ou double-cliquez simplement sur `test_api.html`

### Test via cURL

```bash
curl -X POST http://localhost:8080/get_web_context \
  -H "Content-Type: application/json" \
  -d '{
    "topic": "scala zio docker",
    "max_sites": 1
  }'
```

### Exemple de Réponse

```json
{
  "success": true,
  "sites_found": 1,
  "sites": [
    {
      "url": "https://zio.dev/guides/tutorials/deploy-a-zio-application-using-docker/",
      "content": "### Tutorial: How to Deploy a ZIO Application Using Docker?\n\n#### Introduction\n\nDocker is a tool that allows us to package..."
    }
  ]
}
```

##  API

### POST /get_web_context

Recherche et scrape des sites web.

**Paramètres:**
- `topic` (string) - Le sujet de recherche
- `max_sites` (int) - Nombre maximum de sites à scraper (1-10)
- `max_chars_per_site` (int, optionnel) - Limite de caractères par site

**Réponse:**
- `success` (boolean) - Succès de l'opération
- `sites_found` (int) - Nombre de sites trouvés
- `sites` (array) - Liste des sites avec leur contenu
  - `url` (string) - URL du site
  - `content` (string) - Contenu en Markdown


## Structure du Projet

```
├── src/
│   └── main/
│       └── scala/
│           └── WebContext.scala    # Code principal de l'API
├── build.sbt                       # Configuration SBT
├── Dockerfile                      # Image Docker de l'application
├── docker-compose.yml              # Configuration Docker Compose
├── test_api.html                   # Interface de test
└── README.md                       # Ce fichier
```
