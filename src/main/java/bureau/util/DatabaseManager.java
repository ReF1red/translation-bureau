package bureau.util;

import bureau.exception.DatabaseException;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseManager {
    public Connection getConnection() {
        Properties settings = new Properties();
        try (Reader input = Files.newBufferedReader(Path.of(".env"))) {
            settings.load(input);
        } catch (IOException | IllegalArgumentException e) {
            throw new DatabaseException("Не удалось прочитать .env. Запустите приложение из папки с pom.xml.", e);
        }

        String port = settings.getProperty("POSTGRES_PORT", "55433");
        String database = settings.getProperty("POSTGRES_DB");
        String user = settings.getProperty("POSTGRES_USER");
        String password = settings.getProperty("POSTGRES_PASSWORD");
        if (database == null || database.isBlank() || user == null || user.isBlank()
                || password == null || password.isBlank() || !port.matches("[0-9]{1,5}")) {
            throw new DatabaseException("Проверьте параметры POSTGRES_DB, POSTGRES_PORT, POSTGRES_USER и POSTGRES_PASSWORD в .env.");
        }

        String url = "jdbc:postgresql://127.0.0.1:" + port + "/" + database;
        Properties connectionSettings = new Properties();
        connectionSettings.setProperty("user", user);
        connectionSettings.setProperty("password", password);
        connectionSettings.setProperty("connectTimeout", "5");
        connectionSettings.setProperty("socketTimeout", "10");

        try {
            return DriverManager.getConnection(url, connectionSettings);
        } catch (SQLException e) {
            if ("28P01".equals(e.getSQLState())) {
                throw new DatabaseException("PostgreSQL отклонил логин или пароль. Проверьте .env и порт " + port + ".", e);
            }
            throw new DatabaseException("Нет подключения к базе на порту " + port + ". Проверьте Docker Compose и .env.", e);
        }
    }
}
