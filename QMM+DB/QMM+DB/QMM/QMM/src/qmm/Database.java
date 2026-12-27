package qmm;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class Database {
    static Connection open() throws SQLException {
        String url = System.getenv("QMM_DB_URL");
        String user = System.getenv("QMM_DB_USER");
        String password = System.getenv("QMM_DB_PASSWORD");
        if (url == null || url.isBlank() || user == null || user.isBlank()
                || "root".equalsIgnoreCase(user) || password == null || password.isBlank()) {
            throw new SQLException("Configure a non-root demo database account.");
        }
        return DriverManager.getConnection(url, user, password);
    }
}
