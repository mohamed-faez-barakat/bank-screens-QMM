package qmm;

import java.math.BigDecimal;
import java.sql.*;

/** Atomic balance and ledger updates for the local educational banking demo. */
final class BankingService {
    private BankingService() {}
    record Balance(BigDecimal amount, int points) {}
    static final class Rejected extends SQLException {
        Rejected(String message) { super(message); }
    }

    static BigDecimal parseAmount(String input) {
        try {
            BigDecimal amount = new BigDecimal(input.trim()).stripTrailingZeros();
            if (amount.signum() <= 0 || amount.compareTo(new BigDecimal("1000000000")) > 0
                    || amount.scale() > 3) throw new NumberFormatException();
            return amount.setScale(3);
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("Enter a positive amount with up to three decimal places.");
        }
    }

    static Balance deposit(int id, BigDecimal amount) throws SQLException {
        validate(id, amount);
        return transact(conn -> {
            int points = amount.divideToIntegralValue(BigDecimal.TEN).intValueExact();
            try (PreparedStatement st = conn.prepareStatement(
                    "UPDATE users SET balance = balance + ?, points = points + ? WHERE id = ? AND role = 'user'")) {
                st.setBigDecimal(1, amount);
                st.setInt(2, points);
                st.setInt(3, id);
                requireOne(st.executeUpdate(), "Account unavailable.");
            }
            ledger(conn, id, null, amount, "deposit");
            return balance(conn, id);
        });
    }

    static Balance withdraw(int id, BigDecimal amount) throws SQLException {
        validate(id, amount);
        return transact(conn -> {
            debit(conn, id, amount);
            ledger(conn, id, null, amount, "withdraw");
            return balance(conn, id);
        });
    }

    static Balance transfer(int sender, String recipient, BigDecimal amount) throws SQLException {
        validate(sender, amount);
        if (recipient == null || recipient.isBlank()) throw new Rejected("Recipient is required.");
        return transact(conn -> {
            int target;
            try (PreparedStatement st = conn.prepareStatement("SELECT id FROM users WHERE username = ? AND role = 'user'")) {
                st.setString(1, recipient.trim());
                try (ResultSet rs = st.executeQuery()) {
                    if (!rs.next()) throw new Rejected("Recipient not found.");
                    target = rs.getInt(1);
                }
            }
            if (sender == target) throw new Rejected("You cannot transfer to yourself.");
            // Lock in a consistent order so concurrent transfers do not overwrite balances.
            try (PreparedStatement st = conn.prepareStatement(
                    "SELECT id FROM users WHERE id IN (?, ?) AND role = 'user' ORDER BY id FOR UPDATE")) {
                st.setInt(1, Math.min(sender, target));
                st.setInt(2, Math.max(sender, target));
                try (ResultSet rs = st.executeQuery()) {
                    if (!rs.next() || !rs.next()) throw new Rejected("Account unavailable.");
                }
            }
            debit(conn, sender, amount);
            try (PreparedStatement st = conn.prepareStatement(
                    "UPDATE users SET balance = balance + ? WHERE id = ? AND role = 'user'")) {
                st.setBigDecimal(1, amount);
                st.setInt(2, target);
                requireOne(st.executeUpdate(), "Recipient unavailable.");
            }
            ledger(conn, sender, target, amount, "transfer");
            return balance(conn, sender);
        });
    }

    private static void validate(int id, BigDecimal amount) throws Rejected {
        if (id <= 0) throw new Rejected("Sign in first.");
        if (amount == null) throw new Rejected("Invalid amount.");
        try { parseAmount(amount.toPlainString()); }
        catch (IllegalArgumentException e) { throw new Rejected(e.getMessage()); }
    }

    private static void debit(Connection conn, int id, BigDecimal amount) throws SQLException {
        try (PreparedStatement st = conn.prepareStatement(
                "UPDATE users SET balance = balance - ? WHERE id = ? AND role = 'user' AND balance >= ?")) {
            st.setBigDecimal(1, amount);
            st.setInt(2, id);
            st.setBigDecimal(3, amount);
            requireOne(st.executeUpdate(), "Insufficient balance or account unavailable.");
        }
    }

    private static Balance balance(Connection conn, int id) throws SQLException {
        try (PreparedStatement st = conn.prepareStatement("SELECT balance, points FROM users WHERE id = ?")) {
            st.setInt(1, id);
            try (ResultSet rs = st.executeQuery()) {
                if (!rs.next()) throw new Rejected("Account unavailable.");
                return new Balance(rs.getBigDecimal(1), rs.getInt(2));
            }
        }
    }

    private static void ledger(Connection conn, int sender, Integer target, BigDecimal amount, String type)
            throws SQLException {
        try (PreparedStatement st = conn.prepareStatement(
                "INSERT INTO transactions (user_id, target_user_id, amount, type, time) VALUES (?, ?, ?, ?, NOW())")) {
            st.setInt(1, sender);
            if (target == null) st.setNull(2, Types.INTEGER); else st.setInt(2, target);
            st.setBigDecimal(3, amount);
            st.setString(4, type);
            requireOne(st.executeUpdate(), "Transaction could not be recorded.");
        }
    }

    private static void requireOne(int rows, String message) throws Rejected {
        if (rows != 1) throw new Rejected(message);
    }

    @FunctionalInterface private interface Work { Balance run(Connection c) throws SQLException; }
    private static Balance transact(Work work) throws SQLException {
        try (Connection conn = Database.open()) {
            conn.setAutoCommit(false);
            try {
                Balance result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try { conn.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }
}
