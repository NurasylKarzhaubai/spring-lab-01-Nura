# Lab 12 — evidence

Student: Karzhaubai Nurasyl, IT1-2411 IS · Variant 3 (AuthorService) · Branch `lab12`

> Labs 7, 8, 9 and 11 are not in this repository, so `lab12` was branched from `lab10`.
> The catalogue books are an in-memory repository (lab 5), so the JPA part of this lab uses a
> new `Author` entity (migration `V5__authors.sql`) and `AuthorService`. The JSON API is
> protected by HTTP Basic (a separate `SecurityFilterChain` for `/api/**`) because the JWT
> chain of lab 11 does not exist here.

## 1. `./mvnw clean verify` — tests-run summary

First run (before the extra test from task 5):

```
[INFO] Tests run: 29, Failures: 0, Errors: 0, Skipped: 4
[INFO] BUILD SUCCESS   (Total time: 24.253 s)
```

Second run (after the extra test):

```
[INFO] Tests run: 30, Failures: 0, Errors: 0, Skipped: 4
[INFO] BUILD SUCCESS   (Total time: 19.829 s)
```

The 4 skipped tests are `AuthorApiIntegrationTest` (no Docker — see section 4).

| Test class | Kind | Tests |
|---|---|---|
| `authors.AuthorServiceTest` | unit (Mockito, no Spring) | 4 + 3 in `@Nested FailureCases` = 7 |
| `web.BookControllerTest` | `@WebMvcTest` slice | 5 |
| `authors.AuthorRepositoryTest` | `@DataJpaTest` slice (**H2 in memory**) | 3 |
| `AuthorApiIntegrationTest` | `@SpringBootTest` + Testcontainers PostgreSQL 17 | 4 (skipped: no Docker) |

## 2. Coverage of package `kz.iitu.springlab.authors` (JaCoCo 0.8.16)

| | Instructions | Lines | Branches |
|---|---|---|---|
| Before | 68 % | 33 / 43 = 76.7 % | 7 / 10 = **70 %** |
| After  | 69 % | 33 / 43 = 76.7 % | 8 / 10 = **80 %** |

Class `AuthorService`: instructions 86 % → 88 %, branches 7/10 (70 %) → 8/10 (80 %); lines 17/19 (89.5 %) in both runs.

## 3. The yellow line that turned green

`AuthorService.java`, line 58:

```java
return country == null ? DEFAULT_COUNTRY : country.trim().toUpperCase(Locale.ROOT);
```

* Before: **yellow** — JaCoCo: "1 of 2 branches missed". Every test passed a country, so the
  `country == null` path had never run.
* Test written: `AuthorServiceTest.aNewAuthorWithoutACountryDefaultsToKazakhstan()` —
  `service.create("Mukhtar Auezov", null)` must store country `"KZ"`.
* After: **green** — "All 2 branches covered."

Screenshots: `jacoco-before-AuthorService.png`, `jacoco-after-AuthorService.png` (in the report).

**Still uncovered.** Line 36, `if (name == null || name.isBlank())`, is still yellow
(2 of 4 branches missed) and line 37 is red. I would **test it, not delete it**: over HTTP the
`@NotBlank` on `AuthorRequest` stops a blank name first, but `AuthorService.create` is a public
method that other callers (a scheduled import, another service) can reach without Bean
Validation, so this guard is the last line of defence for a `NOT NULL` column.

## 4. Docker was not available

Command and error:

```
PS C:\Users\nuras\IdeaProjects\spring-lab-01> docker info
docker : Имя "docker" не распознано как имя командлета, функции, файла сценария или
выполняемой программы. ... CommandNotFoundException
```

During `./mvnw clean verify` Testcontainers 2.0.5 reported:

```
ERROR o.t.d.DockerClientProviderStrategy -- Could not find a valid Docker environment.
[WARNING] Tests run: 4, Failures: 0, Errors: 0, Skipped: 4 -- in kz.iitu.springlab.AuthorApiIntegrationTest
```

The class is annotated `@Testcontainers(disabledWithoutDocker = true)`, so it is reported as
skipped, not silently passed and not `@Disabled`. H2 was **not** substituted for it.

**What this test proves that `@DataJpaTest` does not:**

1. The real **Flyway migrations V1–V5 run on an empty PostgreSQL 17**. `@DataJpaTest` uses
   H2 in memory and a Hibernate-generated schema (`create-drop`), so a migration with
   PostgreSQL-incompatible SQL, or an entity that does not match the migrated table
   (`ddl-auto=validate`), would pass there and fail in production.
2. **The SQL dialect is the real one**: `ignoreCase` queries, identity columns, `numeric(19,2)`
   and `boolean` are executed by PostgreSQL, not by H2's compatibility layer.
3. **The whole stack is wired**: Tomcat on a random port, the `/api/**` security chain with
   HTTP Basic, BCrypt hashes from migration V4 checked by `DatabaseUserDetailsService`,
   `@Valid`, JSON, the `@RestControllerAdvice` (404, 409) and transactions — create, read back,
   delete, then 404; delete an author who has books → 409; `user` may not POST → 403.

## 5. Security in the slice test

`BookControllerTest` imports the real `SecurityConfiguration` and runs each request as
`@WithMockUser(roles = "USER" | "ADMIN")`. Security was **not** switched off
(`excludeAutoConfiguration`), so the slice also proves the rules: an anonymous request gets
401 and a USER posting a book gets 403, while the validation test runs as ADMIN.
