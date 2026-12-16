package ticketx.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import ticketx.data.DBConnection;
import ticketx.model.Movie;

import static ticketx.data.DataStore.*;
import static ticketx.util.InputUtil.*;

public class MovieService {

    private static Movie buildMovie(ResultSet rs, Connection con) throws SQLException {

        Movie m = new Movie(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("theatre"),
                rs.getString("genre"),
                rs.getString("language"),
                rs.getDouble("price"),
                rs.getInt("total_seats"),
                rs.getBoolean("weekend"));

        String sql = "SELECT seat_no, is_booked FROM seats WHERE movie_id = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, m.id);
            try (ResultSet sr = ps.executeQuery()) {
                while (sr.next()) {
                    m.seats.put(sr.getInt("seat_no"), sr.getBoolean("is_booked"));
                }
            }
        }

        return m;
    }

    public static ArrayList<Movie> getAllMovies() {
        ArrayList<Movie> list = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM movies ORDER BY id");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(buildMovie(rs, con));
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }

        return list;
    }

    public static Movie findMovie(int id) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM movies WHERE id = ?")) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return buildMovie(rs, con);
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }

        return null;
    }

    

    public static void displayMovies() {
        System.out.println("\n========== AVAILABLE SHOWS ==========");

        for (Movie m : getAllMovies()) {
            System.out.println(m.id + ". " + m.name
                    + " | Theatre: " + m.theatre
                    + " | Genre: " + m.genre
                    + " | Language: " + m.language
                    + " | Price: Rs." + m.price
                    + " | Available Seats: " + getAvailableSeats(m));
        }
    }

    public static void searchMovie() {
        String search = readLine("Enter movie name or genre: ").toLowerCase();

        boolean found = false;

        for (Movie m : getAllMovies()) {
            if (m.name.toLowerCase().contains(search)
                    || m.genre.toLowerCase().contains(search)) {

                System.out.println(m.id + ". " + m.name
                        + " | " + m.theatre
                        + " | " + m.genre
                        + " | Rs." + m.price);
                found = true;
            }
        }

        if (!found) {
            System.out.println("No movies found!");
        }
    }

    public static void recommendMovies() {
        String genre = readLine("Enter your favourite genre: ");

        boolean found = false;

        System.out.println("\nRecommended Movies:");

        for (Movie m : getAllMovies()) {
            if (m.genre.equalsIgnoreCase(genre)) {
                System.out.println(m.name + " (" + m.theatre + ") - Rs." + m.price);
                found = true;
            }
        }

        if (!found) {
            System.out.println("No recommendations available.");
        }
    }

    

    public static int getAvailableSeats(Movie m) {
        int count = 0;

        for (boolean booked : m.seats.values()) {
            if (!booked) {
                count++;
            }
        }

        return count;
    }

    public static void displaySeats(Movie m) {
        System.out.println("\n========== SEAT LAYOUT (" + m.label() + ") ==========");

        for (int i = 1; i <= m.totalSeats; i++) {

            if (m.seats.get(i)) {
                System.out.print("[ XX] ");
            } else {
                System.out.print(String.format("[%3d] ", i));
            }

            if (i % ROW_SIZE == 0) {
                System.out.println();
            }
        }

        System.out.println("\nXX = Booked");
    }

    public static ArrayList<Integer> findBlocks(Movie m, int n) {

        ArrayList<Integer> starts = new ArrayList<>();

        for (int rowStart = 1; rowStart <= m.totalSeats; rowStart += ROW_SIZE) {

            int rowEnd = Math.min(rowStart + ROW_SIZE - 1, m.totalSeats);

            for (int s = rowStart; s + n - 1 <= rowEnd; s++) {

                boolean allFree = true;

                for (int k = s; k < s + n; k++) {
                    if (m.seats.get(k)) {
                        allFree = false;
                        break;
                    }
                }

                if (allFree) {
                    starts.add(s);
                }
            }
        }

        return starts;
    }

    public static ArrayList<Integer> seatRange(int start, int n) {
        ArrayList<Integer> list = new ArrayList<>();
        for (int k = start; k < start + n; k++) {
            list.add(k);
        }
        return list;
    }
}
