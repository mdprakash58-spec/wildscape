# WildScape Java backend

The existing HTML, CSS, JavaScript, and video files remain in the project root and are packaged by Maven as Spring Boot static resources. The Python Flask backend files are retained until the Java backend has passed the database and browser-flow checks.

## Local setup

Java 21 and the MySQL80 service are already installed on this Windows laptop. Apache Maven 3.9.16 is installed project-locally under `.tools`; no system PATH or administrator change is required. Maven dependencies are cached under `.tools/m2repo`.

In PowerShell, from this project folder, run:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\setup-mysql.ps1
```

Enter the admin account email, then the MySQL root password at MySQL's hidden password prompt. The script creates the `wildscape` database and scoped `wildscape_app` account if needed, and writes generated credentials to the ignored `.env` file. Register the chosen admin email in the website to create the administrator account.

Start the site:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run-wildscape.ps1
```

Open `http://127.0.0.1:8080/`. The admin dashboard is at `/admin.html` and uses the configured administrator account. Demo hotel records are clearly labeled; replace them with verified hotel listings before accepting real reservations. After the server starts, a second PowerShell window can run `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\\smoke-test.ps1` to exercise APIs and remove its temporary database records.

The Python backend (`app.py`, `setup_database.py`, and its requirements/config examples) remains available until Java/MySQL end-to-end checks are complete.