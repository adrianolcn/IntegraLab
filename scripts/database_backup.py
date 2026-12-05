#!/usr/bin/env python3
"""Backup and restore drill using PostgreSQL client tools and PG* environment variables."""
import argparse
import os
import pathlib
import re
import subprocess
import tempfile
import uuid

PREFIX = []

def run(*args, **kwargs):
    return subprocess.run([*PREFIX, *args], check=True, **kwargs)


def main():
    global PREFIX
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["backup", "restore-check"])
    parser.add_argument("file", type=pathlib.Path)
    parser.add_argument("--container", help="Use PostgreSQL tools inside this local Docker container")
    args = parser.parse_args()
    if args.container:
        if not re.fullmatch(r"[A-Za-z0-9_.-]+", args.container):
            parser.error("Invalid container name")
        PREFIX = ["docker", "exec", "-i", "--env", "PGHOST=/var/run/postgresql", "--env", "PGPORT=5432"]
        for name in ("PGUSER", "PGPASSWORD", "PGDATABASE"):
            if name in os.environ:
                PREFIX += ["--env", name]
        PREFIX += [args.container]
    server = run("psql", "--no-psqlrc", "--tuples-only", "--no-align", "--command", "show server_version_num", capture_output=True, text=True)
    client = run("pg_dump", "--version", capture_output=True, text=True)
    if int(server.stdout.strip()) // 10000 != int(re.search(r"PostgreSQL\) (\d+)", client.stdout).group(1)):
        parser.error("Use PostgreSQL client tools with the same major version as the server (or --container)")
    os.umask(0o077)
    if args.action == "backup":
        database = os.environ.get("PGDATABASE", "")
        if not re.fullmatch(r"[A-Za-z0-9_]{1,63}", database):
            parser.error("Set PGDATABASE to a database name; use PGHOST/PGUSER/PGPASSWORD separately")
        if args.file.exists():
            parser.error("Destination already exists; select a new backup file")
        with tempfile.NamedTemporaryFile(dir=args.file.parent, delete=False) as output:
            temporary = pathlib.Path(output.name)
            try:
                run("pg_dump", "--format=custom", "--no-owner", "--no-acl", "--dbname", database, stdout=output)
                output.flush()
                # Hard-link creation refuses to overwrite an existing destination.
                os.link(temporary, args.file)
            finally:
                temporary.unlink(missing_ok=True)
        print("Backup created with owner-only permissions:", args.file)
    else:
        if not args.file.is_file():
            parser.error("Backup file does not exist")
        with args.file.open("rb") as archive:
            run("pg_restore", "--list", stdin=archive, stdout=subprocess.DEVNULL)
        target = "integralab_restore_" + uuid.uuid4().hex[:16]
        created = False
        try:
            run("createdb", target)
            created = True
            with args.file.open("rb") as archive:
                run("pg_restore", "--no-owner", "--no-acl", "--exit-on-error", "--dbname", target, stdin=archive)
            check = "SELECT CASE WHEN (SELECT bool_and(success) FROM flyway_schema_history) AND (SELECT count(*) FROM tracks)>0 AND (SELECT count(*) FROM learning_modules)>0 THEN 'RESTORE_OK' ELSE 'RESTORE_FAILED' END"
            result = run("psql", "--no-psqlrc", "--set=ON_ERROR_STOP=1", "--dbname", target, "--tuples-only", "--no-align", "--command", check, capture_output=True, text=True)
            if result.stdout.strip() != "RESTORE_OK":
                raise RuntimeError("Restored database failed catalog/migration checks")
            print("Restore drill passed:", target)
        finally:
            # Only remove a fresh database this invocation successfully created.
            if created:
                run("dropdb", target)


if __name__ == "__main__":
    main()
