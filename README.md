# User Activity tracker

Command line activity tracker

## Requirements

- Maven
- Java 25

## Build and Run

1. `mvn clean package`
2. `java -jar ./target/user-activity-tracker-1.0.jar`

## Commands

Commands are read from STDIN, one per line, and processed asynchronously.
Blank lines are skipped. An invalid command is logged and ignored; it never stops the application.

### Syntax

```
COMMAND_NAME(argument)
```

- Command names are **upper-case** (`LOGIN`, not `login`).
- Whitespace around the name, the parentheses and the argument is allowed: `LOGIN( alice )`.
- `user_id` may contain only letters, digits, `_` and `-` (`[A-Za-z0-9_-]+`).

### Overview

| Command                | Argument  | Description                                     |
|------------------------|-----------|-------------------------------------------------|
| `LOGIN(user_id)`       | `user_id` | Logs in a user                                  |
| `LOGOUT(user_id)`      | `user_id` | Logs out a user                                 |
| `DATA_MODIFY(user_id)` | `user_id` | Records a data modification by a logged-in user |
| `STATS()`              | none      | Prints the application statistics               |
| `EXIT()`               | none      | Gracefully terminates the application           |

### Details

#### `LOGIN(user_id)`

Logs in the user.

- A user who is already logged in cannot log in again; the command is ignored.

#### `LOGOUT(user_id)`

Logs out the user.

- A user who is not logged in cannot be logged out; the command is ignored.

#### `DATA_MODIFY(user_id)`

Indicates that a logged-in user is modifying data.

- If the user is not logged in, the command is ignored.
- Every accepted command creates its own modification entry, so repeated commands
  for the same `user_id` are all counted.

#### `STATS()`

Prints the application statistics:

- the number of currently logged-in users,
- the number of data modifications per user.

#### `EXIT()`

Gracefully terminates the application. Commands already submitted are processed before shutdown.
End of input (Ctrl+D or the end of a piped file) shuts the application down the same way.

### Invalid input

| Input              | Reason                                 |
|--------------------|----------------------------------------|
| `login(alice)`     | Unknown command (names are upper-case) |
| `LOGIN()`          | `user_id` is required                  |
| `LOGIN(alice bob)` | Malformed command                      |
| `LOGIN(al!ce)`     | Invalid `user_id` characters           |
| `STATS(alice)`     | `STATS` takes no arguments             |
| `FOO(alice)`       | Unknown command                        |

### Example

The `#` annotations are explanations only; do not type them, they would make the line invalid.

```
LOGIN(alice)
LOGIN(alice)         # ignored, already logged in
DATA_MODIFY(alice)
DATA_MODIFY(alice)
DATA_MODIFY(bob)     # ignored, bob is not logged in
STATS()
LOGOUT(alice)
EXIT()
```
