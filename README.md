# Sgt

A starting point for building a modular monolith with Spring Boot, structured around domain-driven design. Spring Modulith enforces the module boundaries, Flyway owns the schema, and Postgres is the only supported database.

Java 25, Spring Boot 4.1, Spring Modulith 2.1.

## Authentication

Every request carries a person's access token from staff, the identity provider. sgt accepts a token only when it is signed with a key staff publishes, names `STAFF_ISSUER` as its issuer, carries `SGT_TOKEN_AUDIENCE` in its audience, and is marked `token_use: user`. Anything else is answered 401 with the usual error envelope and a `WWW-Authenticate: Bearer` header.

Who the caller is comes from the token alone. `CallerArgumentResolver` hands each controller a `Caller` read from `sub` and `roles`, under the claim names set in `sgt.security.claims.*`. The field sheet mapper turns it into the actor a command needs, and refuses with 403 a caller not acting in the operation's role:

| Endpoints | Role |
|---|---|
| Pending tasks, upload link, submitting a field sheet | `field-agent` |
| Field sheet list, detail and scan, approving, rejecting, relinking | `general-management-assistant` |
| Task detail | Either |

`admin` passes every check. A person holding several roles acts as one at a time and switches by getting a new token, and nobody reviews a field sheet they submitted.

sgt calls poi and the staff directory as itself, with tokens it gets from staff through the client credentials grant under the `poi` and `directory` registrations. The person behind a request is never forwarded. The beneficiary registry is still called with its API key.

## Requirements

Docker has to be available for `./mvnw verify`. That half of the suite starts a throwaway Postgres container, so nothing needs to be installed or running beforehand, and it never touches a local database.

Running the application needs a local Postgres instance you provision yourself, with the PostGIS extension installed (on Fedora, the `postgis` package). The setup script below creates the extension in the database, but the binaries have to be present first.

## Setting up a local database

The application uses two Postgres roles rather than one shared credential:

| Role | Privileges | Used by |
|---|---|---|
| `sgt_migrator` | Owns the schema, full DDL | Flyway, at startup |
| `sgt_app` | `SELECT`, `INSERT`, `UPDATE`, `DELETE` | The application, at runtime |

The runtime credential cannot create, alter, or drop tables. A leaked credential or an injection bug can tamper with data; it cannot destroy the schema.

[`scripts/db/setup-roles.sql`](scripts/db/setup-roles.sql) creates both roles and the database. It reads the passwords from the environment so they stay out of your shell history. Run it with:

```sh
export SGT_MIGRATOR_PASSWORD='...'
export SGT_APP_PASSWORD='...'
sudo -u postgres --preserve-env=SGT_MIGRATOR_PASSWORD,SGT_APP_PASSWORD \
    psql -v ON_ERROR_STOP=1 -f scripts/db/setup-roles.sql
```

`sudo` resets the environment by default, so `--preserve-env` is required for the script to see the two passwords; without it they come through empty, and `ON_ERROR_STOP=1` makes the script abort instead of continuing with an empty password.

Then copy [`.env.example`](.env.example) to `.env` and fill in the same two passwords. `.env` is gitignored.

```sh
cp .env.example .env
```

The database properties in `application.properties` have no fallback defaults. A missing `DB_URL` or `FLYWAY_URL` fails at startup rather than silently connecting somewhere unintended.

## Setting up the scan store

Field sheets' scanned PDFs live in an S3-compatible object store. The browser uploads and opens them through presigned links sgt hands out, so the store must be reachable from the browser and allow the web app's origin. Locally that store is a single-node [Garage](https://garagehq.deuxfleurs.fr/) in Docker:

```sh
scripts/scans/start-garage.sh
```

The first run lays out the node, creates the `field-sheets` bucket, imports the dev key `.env.example` already names, and allows `http://localhost:4200` to `PUT` and `GET`. Later runs only start the container again; the data stays in the `sgt-garage-meta` and `sgt-garage-data` volumes.

## Running

In VS Code, run the **Sgt (Spring Boot)** configuration. It automatically reads `.env` through the `envFile` setting in [`.vscode/launch.json`](.vscode/launch.json).

From a shell, export the variables yourself first, since nothing loads `.env` implicitly:

```sh
set -a; source .env; set +a
./mvnw spring-boot:run
```

Both paths end up with the same variables resolved.

Flyway applies any pending migrations from `src/main/resources/db/migration` at startup, connecting as `sgt_migrator`. Hibernate is set to `validate`, so the schema belongs to the migrations and entities are checked against it.

## Tests

In VS Code, use the Testing view or the gutter icons next to each test. From a shell:

```sh
./mvnw verify   # everything
./mvnw test     # only the tests that need no database
```

Classes named `*IT` need Docker and run under failsafe, in `verify`. Classes named `*Test` run under surefire, in `test`, and never touch a container.

The suite starts one Postgres container, runs `setup-roles.sql` inside it to create the roles, and shares that container across every test class. Flyway migrates the fresh database the first time a test boots the application context. The first run pulls the Postgres image.

Because the tests execute the real `setup-roles.sql`, breaking the privilege model there turns the build red.

[`DatabaseRoleSeparationIT`](src/test/java/lat/soulware/sgt/platform/DatabaseRoleSeparationIT.java) connects with the application's own datasource and asserts that `sgt_app` can write rows and cannot change the schema.

If you rename the roles or the database in `setup-roles.sql`, update the matching constants in [`PostgresIntegrationTest`](src/test/java/lat/soulware/sgt/support/PostgresIntegrationTest.java) and the values in `.env.example`.

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs `test` on every push to any branch, and `verify` on pull requests and on pushes to `main` and `develop`.

For further explanation on tests, check [the testing note](docs/testing.md).

## Layout

```
sgt/
├── .github/workflows/      CI
├── deploy/examples/        reference configs for Nginx and PgBouncer
├── docs/                   design notes
├── scripts/db/             database provisioning
└── src/
    ├── main/
    │   ├── java/           application code, one package per module
    │   └── resources/      Flyway migrations and message bundles
    └── test/java/
        ├── architecture/   module boundaries and the shape of the code itself
        ├── i18n/           message bundles against the exception hierarchy
        ├── platform/       tests of the schema, migrations, and database roles
        ├── shared/         the kernel's own units, mirroring src/main
        └── support/        shared test fixtures
```

## Further reading

[docs/ddd.md](docs/ddd.md) covers the two distinctions the model rests on (value objects against entities, entities against aggregate roots), why a repository serves only a root, how references cross boundaries, why cross-aggregate consistency is eventual, what a module publishes as its language and what publishing commits it to, and why reads answer a different question from writes.

[docs/packaging.md](docs/packaging.md) covers the package layout of a module, the criteria that decide where a type goes, what the published surface is, and the rules the build enforces to keep it that way.

[docs/shared-kernel.md](docs/shared-kernel.md) covers the base types every module builds on: the identity and model hierarchy, what each generic bound rejects, the persistence adapter base, and how to choose between the domain exceptions.

[docs/persistence.md](docs/persistence.md) covers the two-role privilege split and why the app never holds DDL rights, the separate paths reads and writes take, what opting into soft deletion commits you to, and what keeps a reference across an aggregate boundary truthful.

[docs/logging.md](docs/logging.md) covers the identifier every request is assigned, the three places it is published, and how a log line, an access log record, and a 5xx body are joined by it.

[docs/scaling.md](docs/scaling.md) covers when to introduce a load balancer and a connection pooler, and the prepared-statement tradeoff that comes with PgBouncer's transaction pooling.

[docs/testing.md](docs/testing.md) covers the test harness, what the platform tests assert, where tests live, how the build splits them by cost, and how CI runs them.
