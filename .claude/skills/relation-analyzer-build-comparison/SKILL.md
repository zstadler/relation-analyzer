---
name: relation-analyzer-build-comparison
description: Compare a relation-analyzer branch with deployment by running both WARs in local Tomcats and diffing their pages and JSON for chosen relations.
---

# Compare relation-analyzer builds

Use this in reviews of changes (the "compare old and new behavior" step), or to show how a change looks.

## Setup (once per session)

1. JDK 8: `apt-get install -y openjdk-8-jdk-headless`; use `JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64` and `LANG=C.UTF-8` for every Maven and Tomcat command.
2. Maven settings outside the repo, mirroring `terracotta-releases` to `https://repo.terracotta.org/maven2` (Maven 3.8+ blocks the `http` repository that `ehcache` 2.4.3 needs). Pass it with `-s`.
3. Tomcat 9: download `org/apache/tomcat/tomcat/<9.0.x>/tomcat-<9.0.x>.zip` from `https://repo.maven.apache.org/maven2` (retry on HTTP 429) and unzip it twice: one copy for the new build on port 8080, one for the old build with `port="8081"` and shutdown `port="8006"` in `conf/server.xml`. Run `chmod +x bin/*.sh` in both.

## Build both versions

1. Old: `git worktree add <old-dir> origin/deployment`, then `mvn -B -s <settings> clean package -DskipTests` there.
2. New: `mvn -B -s <settings> clean package` in the branch checkout, which runs the tests. Add `-Dapp.revision=<40-char commit>` to see the footer as published images show it.
3. Deploy each WAR by unpacking it as `webapps/ROOT` (clear `work/` and `temp/` first), with absolute paths inside `(cd ... && jar xf ...)`.
4. Start each with `CATALINA_OPTS="-DoverpassUrl=https://mapeak.com/api/interpreter -Xmx512m -Dfile.encoding=UTF-8" CATALINA_BASE=<dir> CATALINA_HOME=<dir> <dir>/bin/catalina.sh start`, and wait until `/` answers 200.

## Compare

For each relation ID, fetch from both ports:
- `analyzeRelation?relationId=<id>&noCache=true`: strip scripts and tags, unescape, collapse whitespace, and compare the text.
- `analyzeRelation/json?relationId=<id>`: parse and compare, ignoring keys the change adds (say which).

Cover each kind of input: plain routes (5504331, 11118267), a `route_master` (13393532), a multipolygon (1689304), and super routes (2206001 with direct ways, 14102853 nested, 19598237 in the Israeli `type=route` form). Report each as same or different, with the first differing text for differences, and check that every difference is intended.

## Optional checks

- Overpass lag or outage: run a small Python HTTP server on 127.0.0.1:8099 that returns a modified tree XML (e.g. an older `version` for a member relation) and start Tomcat with `-DoverpassUrl=http://localhost:8099/api/interpreter`. Check the page message, the log line in `logs/catalina.out`, and that a retry after serving the correct tree works without "no cache". Stop the server to check the unavailable message.
- Memory: run `jcmd <pid> GC.run`, sample `jstat -gc <pid>` every 0.25 s during a large request (1988880, D8 Rhein-Route), and report the base, peak and after-GC heap.
- Smoke test: `REVISION=<commit> src/test/smoke/smoke-test --base-url=http://localhost:8080/`.
- Screenshots: Playwright with an installed Chrome and `--no-proxy-server`, clipped to the section that changed.

## Clean up

Stop both Tomcats with `catalina.sh stop` (only the ones you started) and run `git worktree remove --force <old-dir>`.
