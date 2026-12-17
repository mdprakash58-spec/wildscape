"""Create WildScape's local MySQL database/user and initialize its app secrets."""

import getpass
import secrets
from pathlib import Path

import mysql.connector
from mysql.connector import Error


PROJECT_DIR = Path(__file__).resolve().parent
ENV_FILE = PROJECT_DIR / ".env"


def main():
    if ENV_FILE.exists():
        raise SystemExit(".env already exists; refusing to overwrite existing credentials.")

    root_password = getpass.getpass("MySQL root password (input hidden): ")
    if not root_password:
        raise SystemExit("A root password is required.")

    app_password = secrets.token_urlsafe(32)
    flask_secret = secrets.token_urlsafe(48)
    connection = None
    cursor = None
    try:
        connection = mysql.connector.connect(
            host="127.0.0.1", port=3306, user="root", password=root_password,
            connection_timeout=5,
        )
        cursor = connection.cursor()
        cursor.execute(
            "CREATE DATABASE IF NOT EXISTS wildscape "
            "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
        )
        cursor.execute("USE wildscape")
        cursor.execute(
            """CREATE TABLE IF NOT EXISTS users (
                id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
                full_name VARCHAR(120) NOT NULL,
                email VARCHAR(254) NOT NULL UNIQUE,
                phone CHAR(10) NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            ) ENGINE=InnoDB"""
        )
        cursor.execute(
            "CREATE USER IF NOT EXISTS 'wildscape_app'@'localhost' IDENTIFIED BY %s",
            (app_password,),
        )
        cursor.execute(
            "ALTER USER 'wildscape_app'@'localhost' IDENTIFIED BY %s",
            (app_password,),
        )
        cursor.execute(
            "GRANT SELECT, INSERT ON wildscape.users TO 'wildscape_app'@'localhost'"
        )
        connection.commit()

        env_text = (
            f"FLASK_SECRET_KEY={flask_secret}\n"
            "MYSQL_HOST=127.0.0.1\nMYSQL_PORT=3306\n"
            "MYSQL_USER=wildscape_app\n"
            f"MYSQL_PASSWORD={app_password}\n"
            "MYSQL_DATABASE=wildscape\nCOOKIE_SECURE=false\n"
        )
        with ENV_FILE.open("x", encoding="utf-8", newline="\n") as env_file:
            env_file.write(env_text)
        print("WildScape database and users table are ready; local .env was created.")
    except Error as error:
        raise SystemExit(
            "Could not configure MySQL. Confirm the MySQL80 service is running and "
            "the root password is correct. MySQL said: " + str(error)
        ) from error
    finally:
        if cursor:
            cursor.close()
        if connection and connection.is_connected():
            connection.close()


if __name__ == "__main__":
    main()
