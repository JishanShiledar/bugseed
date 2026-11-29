package dev.bugseed.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Direct SQL on the test database, for two jobs the API cannot do:
 * checking what was really saved (for example "exactly one run row"), and
 * setting up a state that would take hundreds of calls (for example "only 4 credits left").
 */
public final class Db {

    private Db() {
    }

    /** Number of runs saved for a user. */
    public static int runCount(String userId) {
        return queryInt("SELECT count(*) FROM runs WHERE user_id = ?", userId);
    }

    /** Number of payments saved for a user with a given status (SUCCEEDED or DECLINED). */
    public static int paymentCount(String userId, String status) {
        return queryInt(
                "SELECT count(*) FROM payments WHERE user_id = ? AND status = ?::\"PaymentStatus\"",
                userId, status);
    }

    public static void setCredits(String userId, int credits) {
        try (Connection connection = connect();
             PreparedStatement statement =
                     connection.prepareStatement("UPDATE users SET credits = ? WHERE id = ?")) {
            statement.setInt(1, credits);
            statement.setString(2, userId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not update credits", e);
        }
    }

    private static int queryInt(String sql, String... parameters) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setString(i + 1, parameters[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed: " + sql, e);
        }
    }

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(Config.dbUrl(), Config.dbUser(), Config.dbPassword());
    }
}
