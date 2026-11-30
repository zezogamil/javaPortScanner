# Java Port Scanner

A command-line TCP port testing tool written in Java, developed as an engineering diploma thesis project.

**Only scan systems you own or are authorized to test.**

This version tests TCP only, one target per run.

## Requirements

A JDK. Tested with OpenJDK 25.

## Build and run

Run these from the project root:

```bash
javac -d out src/Main.java src/portscanner/*.java
java -cp out Main <host> <ports>
```

Example:

```bash
java -cp out Main 127.0.0.1 22,80,8000-8010
```

- `<host>`: an IPv4 address, IPv6 address or hostname. CIDR ranges are not supported.
- `<ports>`: ports and ranges from 1 to 65535, separated by commas.

## Scope file

A run needs a `scope.txt` file in the current directory, listing the targets you are allowed to test, one per line. Lines starting with `#` are comments. The included file allows only the local machine (`127.0.0.1` and `::1`).

Entries are matched as text (ignoring case), so write the target the same way you type it. For a hostname, list both the name and the IP address it resolves to.

A target that is not listed is not contacted. Its ports are reported as `ERROR`.

## Results

| State | Meaning |
|---|---|
| `OPEN` | The connection succeeded. |
| `CLOSED` | The connection was refused. Marked `unverified`: a firewall or other middlebox may have sent the refusal. |
| `FILTERED` | No answer before the timeout (3 seconds). |
| `ERROR` | The port could not be tested, for example invalid port, out of scope, DNS failure or no route. |

Exit code: `0` if no result is `ERROR`, `1` if at least one is, `2` for a usage or scope file problem.

Each run that passes the argument and scope file checks writes an audit record to `audit.log`. Records are kept for 365 days. The tool does not delete them; removing old records is the operator's task.

## Tests

No test library is needed.

```bash
javac -d out src/portscanner/*.java test/portscanner/*.java
for t in PortSpec Target ScanOptions ScanRequest ScanResult; do
  java -cp out portscanner.${t}Test
done
```
