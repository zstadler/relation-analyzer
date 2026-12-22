# How to use Dockerfile

Dockerfile in this repository creates Relation Analyzer instance running on port
8080.

This image is based on Tomcat image. The relation search uses an Overpass API
server. The image supports following environment variables:
* `OVERPASS_URL` - Overpass API interpreter URL, by default
  `https://overpass-api.de/api/interpreter`
* `RA_MAX_HEAP` - maximum Java heap size, by default `512m`; set it empty to
  use the JVM default
* `VALHALLA_URL` - Valhalla server URL for the elevation profile, by default
  `https://valhalla1.openstreetmap.de`


You can build the image using command:
```
docker build -t relation-analyzer .
```

# Using the published image
The `Docker image` GitHub Actions workflow builds the image on every push, pull
request and manual run. On the default branch, when the `DOCKERHUB_TOKEN`
secret is set, it also publishes the image to Docker Hub as
`<user>/relation-analyzer`, tagged `latest` and `sha-<commit>`.

Publishing uses these GitHub repository settings:
* `DOCKERHUB_TOKEN` secret - Docker Hub access token with write access
* `DOCKERHUB_USERNAME` variable - Docker Hub account `<user>`, by default the
  GitHub account that owns the repository

You can run the published image using command:
```
docker run -p 8080:8080 zstadler/relation-analyzer
```

# Using docker-compose
`docker-compose.yml` provides full environment for Relation Analyzer. It
exposes Relation Analyzer on Docker host port 80. Set `OVERPASS_URL` there to
use another Overpass API server. It uses the `zstadler/relation-analyzer` image
from Docker Hub. Set `DOCKERHUB_USERNAME` to use another Docker Hub account.

To startup your environent use:
```
docker-compose up .
```

Add `-d` option if you want the docker containers to run in background.

If you have updated any files within repository running:
```
docker-compose up --build
```
will update the images if needed and recreate containers if needed.
