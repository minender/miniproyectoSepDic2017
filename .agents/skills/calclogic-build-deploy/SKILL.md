---
name: calclogic-build-deploy
description: Build CalcLogic WAR with JDK 8 and Maven, redeploy to the local Tomcat 9 Docker container (calclogic-web), inspect Tomcat logs, and verify the web app at http://localhost:8080/CalcLogic/. Use whenever compiling, deploying, or debugging runtime errors in CalcLogic.
---

# Build & Deploy CalcLogic Locally

## Prerequisites
* **JDK 8 (Scoop):** `C:\Users\Asus\scoop\apps\temurin8-jdk\current`
* **Maven (Scoop):** `C:\Users\Asus\scoop\apps\maven\current\bin\mvn.cmd`
* **Docker containers** on network `calclogic-net`:
  * `calclogic-db` (`postgres:11-alpine`, port `5432`, DB `namedb`, user `userdb`, pass `password`)
  * `calclogic-web` (`tomcat:9.0-jdk8-temurin`, port `8080`, mounts `target/CalcLogic.war`)

## 1. Build the WAR
Always set `JAVA_HOME` to JDK 8 and pass `.mvn/custom-settings.xml` (required for `javax.validation:validation-api:1.1.1-SNAPSHOT` on the HTTP JBoss repo):

```powershell
$env:JAVA_HOME='C:\Users\Asus\scoop\apps\temurin8-jdk\current'
C:\Users\Asus\scoop\apps\maven\current\bin\mvn.cmd -s c:\Users\Asus\Desktop\maestria\tesis\miniproyectoSepDic2017\.mvn\custom-settings.xml -f c:\Users\Asus\Desktop\maestria\tesis\miniproyectoSepDic2017\pom.xml package -DskipTests
```

If ANTLR `.g4` grammars were modified, run `clean package` instead of `package` so generated parsers are refreshed.

## 2. Redeploy to Tomcat 9
Because `target/CalcLogic.war` is bind-mounted into `calclogic-web`, restart the container after building:

```powershell
docker restart calclogic-web
```

## 3. Check Logs and Health
Wait ~30–35 seconds for Spring/Hibernate initialization, then check logs and HTTP status:

```powershell
docker logs --tail 60 calclogic-web
curl.exe -s -o NUL -w "%{http_code}" http://localhost:8080/CalcLogic/
```

Expected status is `302` (redirect to login/index) or `200`. Look in `docker logs` for `Deployment of web application archive [/usr/local/tomcat/webapps/CalcLogic.war] has finished` and check for any `BeanCreationException` or Hibernate errors.
