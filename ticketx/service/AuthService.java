package ticketx.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import ticketx.data.DBConnection;

import static ticketx.data.DataStore.*;
import static ticketx.util.InputUtil.*;

public class AuthService {

    public static void register() {
        String username = readLine("Enter username: ");

        if (username.isEmpty()) {
            System.out.println("Username cannot be empty!");
            return;
        }

        String password = readLine("Enter password: ");

        if (password.isEmpty()) {
            System.out.println("Password cannot be empty!");
            return;
        }

        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();

            System.out.println("Registration successful!");

        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            System.out.println("Username already exists!");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    public static boolean login() {
        String username = readLine("Username: ");
        String password = readLine("Password: ");

        String sql = "SELECT 1 FROM users WHERE username = ? AND password = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    currentUser = username;
                    System.out.println("Welcome " + username + "!");
                    return true;
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }

        System.out.println("Invalid login!");
        return false;
    }
}
