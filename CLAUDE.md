# Relation Analyzer

Spring MVC 3.2 web application (Java 8, JSP, Tomcat 9) that analyzes OpenStreetMap relations. This fork runs at https://ra.mapeak.com.

## Branches and deployment

- `deployment` is the default and integration branch. Feature branches start from it and are squash-merged into it.
- Pushes to `deployment` publish the Docker image [`zstadler/relation-analyzer`](https://hub.docker.com/r/zstadler/relation-analyzer) (`latest` and `sha-<commit>`) to Docker Hub. Pull requests only build it.
- Set `OVERPASS_URL` when running the image. Production points it to a local [`wiktorn/overpass-api`](https://hub.docker.com/r/wiktorn/overpass-api) container.

## Building and testing

- Use JDK 8, and run Maven with `LANG=C.UTF-8`, otherwise the charset test fails.
- Maven 3.8 and newer block the `http` Terracotta repository that `ehcache` 2.4.3 needs. Locally, mirror `terracotta-releases` to `https://repo.terracotta.org/maven2` in a `settings.xml` passed with `-s`. The Docker build is not affected.
- `mvn package` runs all unit tests. The Docker build runs `mvn package` too and stops when a test fails.
- `src/test/smoke/smoke-test --base-url=<url>` checks a running instance, using live OSM and Overpass data. Set `REVISION` to the built commit to check the footer version.
- To run the WAR locally, unpack it as `webapps/ROOT` of a Tomcat 9 (the zip is on Maven Central as `org.apache.tomcat:tomcat`) and set `CATALINA_OPTS="-DoverpassUrl=https://mapeak.com/api/interpreter"`.

## Tests

- Tests extend `TestBase` (Spring context `src/test/resources/test-context.xml`) and mock HTTP with `MockRestServiceServer` through `TestUtils.prepareRestTemplateForRelation` and `TestUtils.prepareRestTemplateForRouteRelation`.
- Fixtures: `src/test/resources/relations/<id>.xml` holds OSM API `/full` responses, `src/test/resources/overpass/tree-<id>.xml` holds Overpass member route trees.
- The test logging configuration only shows `WARN` and above.

## Design notes

- The analysis library is `de.grundid.osmtools:osm-tools-ra` 1.2.2 from Maven Central, sources jar included. Its converter keeps only way members.
- `RouteRelationLoaderService` replaces the library's loader (`@Primary`). For a `route` or `superroute` with route members, it loads the whole member route tree in one Overpass request, checks that the relation versions match the `/full` response, and flattens the ways into a `RouteRelation` with `MemberRoute`s. A version mismatch shows `overpass.outdated` and logs an `INFO` line.
- Ways shared between member routes are kept once per member route, since the route really travels them twice.
- `/analyzeRelation/json` is written by Jackson 2, so JSON annotations must come from `com.fasterxml.jackson`.
- The `relation` cache never expires; the "no cache" option is the only way to see later edits (issue #6).
- Messages live in `content.properties` and `content_de.properties` (German uses "du"); `MessagesTest` checks that each error code listed in it has a message and a `.desc` text in both files.
- The footer version is the commit passed to the Docker build as `REVISION`, otherwise the `pom.xml` version.

## Skills

- Skills for this repo live in `.claude/skills/` and nowhere else; create and update them there, not as account skills.
- Update a skill in the same PR as any change that affects it, such as the build, the local Tomcat setup or the test relations.
- `relation-analyzer-build-comparison` compares a branch with `deployment` by running both builds side by side.
