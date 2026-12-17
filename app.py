import os
import re
from pathlib import Path

import mysql.connector
from dotenv import load_dotenv
from flask import Flask, jsonify, request, send_from_directory, session
from mysql.connector import Error, IntegrityError
from werkzeug.security import check_password_hash, generate_password_hash


BASE_DIR = Path(__file__).resolve().parent
load_dotenv(BASE_DIR / ".env")
app = Flask(__name__, static_folder=None)
app.config.update(
    SECRET_KEY=os.environ.get("FLASK_SECRET_KEY", ""),
    SESSION_COOKIE_HTTPONLY=True,
    SESSION_COOKIE_SAMESITE="Lax",
    SESSION_COOKIE_SECURE=os.environ.get("COOKIE_SECURE", "false").lower() == "true",
)


def database_connection():
    required = ("MYSQL_HOST", "MYSQL_USER", "MYSQL_PASSWORD", "MYSQL_DATABASE")
    missing = [name for name in required if not os.environ.get(name)]
    if missing:
        raise RuntimeError("Database environment is incomplete: " + ", ".join(missing))
    return mysql.connector.connect(
        host=os.environ["MYSQL_HOST"],
        port=int(os.environ.get("MYSQL_PORT", "3306")),
        user=os.environ["MYSQL_USER"],
        password=os.environ["MYSQL_PASSWORD"],
        database=os.environ["MYSQL_DATABASE"],
        connection_timeout=5,
    )


def json_error(message, status):
    return jsonify({"status": "error", "message": message}), status


@app.get("/")
def home():
    return send_from_directory(BASE_DIR, "index.html")


@app.get("/<path:filename>")
def frontend_file(filename):
    if filename.startswith(".") or Path(filename).suffix.lower() not in {
        ".html", ".css", ".js", ".mp4", ".png", ".jpg", ".jpeg", ".webp", ".ico"
    }:
        return json_error("Not found.", 404)
    return send_from_directory(BASE_DIR, filename)


@app.get("/api/test")
def test_backend():
    return jsonify({"status": "success", "message": "WildScape backend is running."})


@app.post("/api/auth/register")
def register():
    data = request.get_json(silent=True) or {}
    name = str(data.get("name", "")).strip()
    email = str(data.get("email", "")).strip().lower()
    phone = str(data.get("phone", "")).strip()
    password = data.get("password", "")

    if not name or len(name) > 120:
        return json_error("Enter a name of up to 120 characters.", 400)
    if not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", email) or len(email) > 254:
        return json_error("Enter a valid email address.", 400)
    if not re.fullmatch(r"\d{10}", phone):
        return json_error("Enter a 10-digit phone number.", 400)
    if not isinstance(password, str) or len(password) < 8:
        return json_error("Password must be at least 8 characters long.", 400)

    connection = cursor = None
    try:
        connection = database_connection()
        cursor = connection.cursor()
        cursor.execute(
            "INSERT INTO users (full_name, email, phone, password_hash) VALUES (%s, %s, %s, %s)",
            (name, email, phone, generate_password_hash(password)),
        )
        connection.commit()
        return jsonify({"status": "success", "message": "Registration successful. You can now log in."}), 201
    except IntegrityError:
        return json_error("An account with this email already exists.", 409)
    except (Error, RuntimeError):
        app.logger.exception("Registration database operation failed")
        return json_error("Registration is temporarily unavailable. Check the database configuration and try again.", 503)
    finally:
        if cursor:
            cursor.close()
        if connection and connection.is_connected():
            connection.close()


@app.post("/api/auth/login")
def login():
    data = request.get_json(silent=True) or {}
    email = str(data.get("email", "")).strip().lower()
    password = data.get("password", "")
    if not email or not isinstance(password, str) or not password:
        return json_error("Enter your email address and password.", 400)

    connection = cursor = None
    try:
        connection = database_connection()
        cursor = connection.cursor(dictionary=True)
        cursor.execute("SELECT id, full_name, email, password_hash FROM users WHERE email = %s", (email,))
        user = cursor.fetchone()
        if not user or not check_password_hash(user["password_hash"], password):
            return json_error("Email or password is incorrect.", 401)
        session.clear()
        session["user_id"] = user["id"]
        session["user_name"] = user["full_name"]
        return jsonify({"status": "success", "message": "Login successful.", "user": {"name": user["full_name"], "email": user["email"]}})
    except (Error, RuntimeError):
        app.logger.exception("Login database operation failed")
        return json_error("Login is temporarily unavailable. Check the database configuration and try again.", 503)
    finally:
        if cursor:
            cursor.close()
        if connection and connection.is_connected():
            connection.close()


if __name__ == "__main__":
    if not app.config["SECRET_KEY"]:
        raise RuntimeError("Set FLASK_SECRET_KEY in your environment before starting WildScape.")
    app.run(host="127.0.0.1", port=5000, debug=False)
