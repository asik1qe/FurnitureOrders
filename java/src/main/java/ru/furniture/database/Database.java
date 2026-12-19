package ru.furniture.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private Database() {
    }

    public static Connection open(Path directory) throws SQLException, IOException {
        Connection db = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("furniture.db"));
        try (Statement statement = db.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            try (var result = statement.executeQuery("PRAGMA user_version")) {
                if (result.next() && result.getInt(1) != 0) {
                    return db;
                }
            }
            db.setAutoCommit(false);
            runScript(statement, directory.resolve("schema.sql"));
            runScript(statement, directory.resolve("seed.sql"));
            db.commit();
            db.setAutoCommit(true);
            return db;
        } catch (SQLException | IOException ex) {
            db.close();
            throw ex;
        }
    }

    private static void runScript(Statement statement, Path file) throws IOException, SQLException {
        for (String query : Files.readString(file).split(";")) {
            if (!query.isBlank()) {
                statement.execute(query.trim());
            }
        }
    }
}
