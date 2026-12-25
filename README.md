# Campus Drive Portal

## Configuration (environment variables)

Spring Boot does **not** automatically load `.env` files. Supply variables via your shell/OS environment before starting the app.

### Windows PowerShell (current session)

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/campus_drive_portal?createDatabaseIfNotExist=true"
$env:DB_USERNAME="your_db_username"
$env:DB_PASSWORD="your_db_password"
$env:JWT_SECRET="replace-with-a-long-random-secret"
$env:SPRING_PROFILES_ACTIVE="dev"   # or "prod"
.\mvnw.cmd spring-boot:run
```

### Windows PowerShell (persist for your user)

```powershell
[System.Environment]::SetEnvironmentVariable("DB_URL","jdbc:mysql://localhost:3306/campus_drive_portal?createDatabaseIfNotExist=true","User")
[System.Environment]::SetEnvironmentVariable("DB_USERNAME","your_db_username","User")
[System.Environment]::SetEnvironmentVariable("DB_PASSWORD","your_db_password","User")
[System.Environment]::SetEnvironmentVariable("JWT_SECRET","replace-with-a-long-random-secret","User")
[System.Environment]::SetEnvironmentVariable("SPRING_PROFILES_ACTIVE","dev","User")
```

Open a new PowerShell session after setting User-level variables.

### Profiles

- `dev` (default): local MySQL defaults for URL/username; `DB_PASSWORD` defaults to empty. `JWT_SECRET` must be supplied via env (no insecure default). Hibernate `ddl-auto=update`. Flyway disabled by default.
- `prod`: requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (no insecure defaults). Hibernate `ddl-auto=validate`. Flyway disabled by default.

### Notes

- Do not commit real credentials. See `.env.example` for variable names.
- Flyway automatic migration is disabled by default (`spring.flyway.enabled=false`). Enable explicitly only when intended.
- Run tests (isolated H2): `.\mvnw.cmd test`
