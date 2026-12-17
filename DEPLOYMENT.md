# WildScape cloud deployment

The Spring Boot app is packaged with the existing HTML, CSS, JavaScript, and video assets. The frontend files are served from the same origin as the API, so browser sessions and Fetch requests continue to work without a separate frontend deployment. The Docker build excludes `.env` and Python files.

## Railway setup

Railway can build this project from its root `Dockerfile` and provides a MySQL service. Create a Railway project, add a MySQL service, and add this project as the app service. Link the app service variables to the MySQL service using Railway's variable reference picker:

- `MYSQL_URL`: `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?sslMode=REQUIRED&serverTimezone=UTC`
- `MYSQL_USER`: `${{MySQL.MYSQLUSER}}`
- `MYSQL_PASSWORD`: `${{MySQL.MYSQLPASSWORD}}`
- `COOKIE_SECURE`: `true`
- `ADMIN_EMAIL`: the email address that should receive admin permissions when registering

If the MySQL service is given a different name than `MySQL`, use that service name in the variable references. Do not upload or paste the local `.env` file; add required values as service variables. Railway provides HTTPS after a public domain is generated for the app service.

Deploy the app service, wait for `/api/health` to pass, generate a public domain in the service's Networking settings, then check that domain in a browser. Database and app services are billed according to the selected Railway plan and actual resource use.

## Run locally

`./mvnw spring-boot:run` or `mvnw.cmd spring-boot:run` starts the app on port 8080. The app listens on the configured port and network interface so a cloud container can route traffic to it.
