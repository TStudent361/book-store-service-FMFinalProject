# Book Store

Web application for an online book store, built with Spring Boot and Thymeleaf. There are two roles:
customers, who browse books and place orders, and employees, who manage books, confirm orders and
block customers. This is the final project of the Java course; the original assignment is in [TASK.md](TASK.md).

## Stack

Java 17, Spring Boot 3.2 (Web MVC, Data JPA, Security, Validation), Thymeleaf, H2 (in-memory),
ModelMapper, Lombok, JJWT, JUnit 5 with MockMvc.

## Running

You need JDK 17 or newer and Maven.

```
mvn spring-boot:run
```

The site is available at http://localhost:8084. The language can be switched in the menu (EN / UK)
or with `?lang=en` / `?lang=uk`.

The database is H2 in memory and is filled from `src/main/resources/sql/sql.sql` on every start,
so everything you create is lost after a restart.

## Demo accounts

| Role     | Email               | Password    |
|----------|---------------------|-------------|
| Employee | john.doe@email.com  | pass123     |
| Customer | client1@example.com | password123 |

Other accounts from `sql.sql` work too. New customers can register on the site (their balance starts at 0).

## What it does

Any logged-in user: list of books with search by title or author, sorting and pagination; book details;
own profile (view and edit).

Customer: shopping cart, placing an order, cancelling an order that is not confirmed yet, balance top-up,
deleting the own account.

Employee: add, edit and delete books; confirm orders; list of customers; block and unblock customers.

## Project structure

```
conf         configuration (security, ModelMapper, i18n, password hashing at startup)
controller   MVC controllers and the global exception handler
dto          data transfer objects
model        JPA entities and enums
repo         Spring Data repositories
service      service interfaces, implementations are in service/impl
security     JWT service, authentication filter, login success handler
cart         shopping cart stored in a cookie
exception    NotFoundException, AlreadyExistException and a few others
```

Templates are in `src/main/resources/templates`, translations in `messages*.properties`.

## Domain model

Diagram from the assignment:

![Domain model](img/Diagram.png)

## Security

- Login goes through a form. After a successful login the server issues a signed JWT in an HttpOnly
  cookie. No HTTP session is used, the filter reads the token on every request.
- On every request the user is loaded from the database again, so blocking a customer or deleting an
  account takes effect immediately.
- Passwords are stored as BCrypt hashes. The passwords from `sql.sql` are hashed when the application starts.
- Access rules by role are configured in `SecurityConfig`. CSRF protection is on, its token is kept in a cookie.
- JWT settings are in `application.properties` (`app.jwt.secret`, `app.jwt.expiration-minutes`).
  The secret can be overridden with the `JWT_SECRET` environment variable.

## Validation, errors, i18n

Input is validated with Bean Validation annotations on the DTOs and errors are shown next to the form fields.
`GlobalExceptionHandler` turns exceptions into an error page with the right HTTP status.
The interface is available in English and Ukrainian.

## Tests

```
mvn clean test
```

This runs the tests provided with the assignment (models, DTOs, exceptions, configuration) and the
controller unit tests in `src/test/.../controller`. The controller tests use standalone MockMvc and small
hand-written fake services (`Fakes.java`), so they need neither a database nor Mockito.

## Notes and limitations

- Balance top-up is a simulation, there is no real payment.
- An order is created without an employee. Confirming it charges the customer's balance and is refused if
  the balance is too low or the customer is blocked. A customer can cancel only an unconfirmed order.
- The cart lives in a cookie and holds at most 25 different books.
- `BookItemDTO` has `bookName` and `quantity` because the provided tests require it
  (the diagram in the assignment shows a `Book` there).
- The default JWT secret in `application.properties` is meant for development only.
