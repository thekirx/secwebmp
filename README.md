# CSSECDV Machine Project

This is a Java Swing application for managing product inventory and user access. It uses SQLite for local data storage.

## Run in NetBeans

1. Download [SQLite JDBC 3.41.2.2](https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.41.2.2/sqlite-jdbc-3.41.2.2.jar) and place `sqlite-jdbc-3.41.2.2.jar` directly inside the `CSSECDV MP` folder.
2. Open `CSSECDV MP` as a project in Apache NetBeans with Java and Ant support.
3. Choose **Clean and Build**, then **Run**. The project includes a SQLite database with demo data.

See [Demo_Script.md](Demo_Script.md) and [Security_Documentation.md](Security_Documentation.md) for the demo walkthrough and implementation details. If a demo step calls for the SQLite command-line tool, use a locally installed [SQLite CLI](https://www.sqlite.org/download.html).
