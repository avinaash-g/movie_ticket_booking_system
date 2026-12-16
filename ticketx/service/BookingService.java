package ticketx.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;

import ticketx.data.DBConnection;
import ticketx.model.Movie;

import static ticketx.data.DataStore.*;
import static ticketx.service.MovieService.*;
import static ticketx.util.InputUtil.*;

public class BookingService {

    

    public static double baseAmount(Movie m, ArrayList<Integer> seats) {

        double total = m.price * seats.size();

        if (m.weekend) {
            total += total * 0.10;
        }

        for (int seat : seats) {
            if (seat >= 6) {
                total += 30;
            }
        }

        return total;
    }

    private static int saveBooking(Movie movie, ArrayList<Integer> seats, double total) throws SQLException {

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                
                String lockSql = "UPDATE seats SET is_booked = TRUE "
                        + "WHERE movie_id = ? AND seat_no = ? AND is_booked = FALSE";

                try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                    for (int seat : seats) {
                        ps.setInt(1, movie.id);
                        ps.setInt(2, seat);
                        if (ps.executeUpdate() != 1) {
                            con.rollback();
                            return -1;
                        }
                    }
                }

                
                int bookingId;
                String bookSql = "INSERT INTO bookings (username, movie_id, amount) VALUES (?, ?, ?)";

                try (PreparedStatement ps = con.prepareStatement(bookSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, currentUser);
                    ps.setInt(2, movie.id);
                    ps.setDouble(3, total);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        bookingId = keys.getInt(1);
                    }
                }

                
                String seatSql = "INSERT INTO booking_seats (booking_id, seat_no) VALUES (?, ?)";

                try (PreparedStatement ps = con.prepareStatement(seatSql)) {
                    for (int seat : seats) {
                        ps.setInt(1, bookingId);
                        ps.setInt(2, seat);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                con.commit();
                return bookingId;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public static void finalizeBooking(Movie selected, ArrayList<Integer> selectedSeats) {

        double total = baseAmount(selected, selectedSeats);

        String coupon = readLine("Enter coupon (SAVE10 / NONE): ");

        if (coupon.equalsIgnoreCase("SAVE10")) {
            total -= total * 0.10;
            System.out.println("Coupon applied!");
        } else if (!coupon.equalsIgnoreCase("NONE") && !coupon.isEmpty()) {
            System.out.println("Invalid coupon, continuing without discount.");
        }

        String food = readLine("Add popcorn for Rs.100? (yes/no): ");

        if (food.equalsIgnoreCase("yes")) {
            total += 100;
        }

        System.out.println("\nSeats: " + selectedSeats);
        System.out.println("Total Amount: Rs." + String.format("%.2f", total));

        String confirm = readLine("Confirm booking? (yes/no): ");

        if (!confirm.equalsIgnoreCase("yes")) {
            System.out.println("Booking cancelled.");
            return;
        }

        try {
            int bookingId = saveBooking(selected, selectedSeats, total);

            if (bookingId == -1) {
                System.out.println("Sorry, one of the seats was just booked by someone else. Please try again.");
                return;
            }

            System.out.println("\n========== BOOKING CONFIRMED ==========");
            System.out.println("Booking ID: " + bookingId);
            System.out.println("Movie: " + selected.name + " (" + selected.theatre + ")");
            System.out.println("Seats: " + selectedSeats);
            System.out.println("Amount: Rs." + String.format("%.2f", total));
            System.out.println("Thank you for booking with TicketX!");

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    

    public static void bookTicket() {

        displayMovies();

        int id = readInt("\nEnter show ID: ");
        Movie selected = findMovie(id);

        if (selected == null) {
            System.out.println("Invalid show ID!");
            return;
        }

        if (getAvailableSeats(selected) == 0) {

            System.out.println("Housefull!");

            String choice = readLine("Join waiting list? (yes/no): ");

            if (choice.equalsIgnoreCase("yes")) {
                joinWaitingList(selected);
            }

            return;
        }

        displaySeats(selected);

        int count = readInt("How many seats? ");

        if (count <= 0 || count > getAvailableSeats(selected)) {
            System.out.println("Invalid seat count!");
            return;
        }

        ArrayList<Integer> selectedSeats = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            int seat = readInt("Enter seat number: ");

            if (seat < 1 || seat > selected.totalSeats
                    || selected.seats.get(seat)
                    || selectedSeats.contains(seat)) {

                System.out.println("Invalid or unavailable seat!");
                return;
            }

            selectedSeats.add(seat);
        }

        Collections.sort(selectedSeats);
        finalizeBooking(selected, selectedSeats);
    }

    private static void joinWaitingList(Movie m) {

        String checkSql = "SELECT 1 FROM waiting_list WHERE username = ? AND movie_id = ?";
        String insertSql = "INSERT INTO waiting_list (username, movie_id) VALUES (?, ?)";

        try (Connection con = DBConnection.getConnection()) {

            try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                ps.setString(1, currentUser);
                ps.setInt(2, m.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("You are already on the waiting list for this show.");
                        return;
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setString(1, currentUser);
                ps.setInt(2, m.id);
                ps.executeUpdate();
            }

            System.out.println("Added to waiting list!");

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    

    public static void groupBooking() {

        displayMovies();

        int id = readInt("\nEnter show ID: ");
        Movie selected = findMovie(id);

        if (selected == null) {
            System.out.println("Invalid show ID!");
            return;
        }

        int size = readInt("How many people in your group (2-" + ROW_SIZE + ")? ");

        if (size < 2 || size > ROW_SIZE) {
            System.out.println("Group size must be between 2 and " + ROW_SIZE + "!");
            return;
        }

        displaySeats(selected);

        ArrayList<Integer> starts = findBlocks(selected, size);

        if (!starts.isEmpty()) {

            System.out.println("\nSeats available together for " + size
                    + " people at " + selected.label() + ":");

            int limit = Math.min(starts.size(), 5);

            for (int i = 0; i < limit; i++) {
                int s = starts.get(i);
                ArrayList<Integer> block = seatRange(s, size);
                System.out.println((i + 1) + ". Seats " + s + " to " + (s + size - 1)
                        + " | Rs." + String.format("%.2f", baseAmount(selected, block)));
            }

            int pick = readInt("Choose an option (0 = see other theatres): ");

            if (pick >= 1 && pick <= limit) {
                finalizeBooking(selected, seatRange(starts.get(pick - 1), size));
                return;
            }

            if (pick != 0) {
                System.out.println("Invalid option!");
                return;
            }

        } else {
            System.out.println("\nNo " + size + " seats together are available at "
                    + selected.label() + ".");
        }

        ArrayList<Movie> altMovies = new ArrayList<>();
        ArrayList<Integer> altStarts = new ArrayList<>();

        for (Movie m : getAllMovies()) {
            if (m.id != selected.id && m.name.equalsIgnoreCase(selected.name)) {

                ArrayList<Integer> blocks = findBlocks(m, size);

                if (!blocks.isEmpty()) {
                    altMovies.add(m);
                    altStarts.add(blocks.get(0));
                }
            }
        }

        if (altMovies.isEmpty()) {
            System.out.println("No other theatre has " + size + " seats together for "
                    + selected.name + ".");
            System.out.println("You can use normal booking to choose seats manually.");
            return;
        }

        System.out.println("\nOther theatres showing " + selected.name
                + " with " + size + " seats together:");

        for (int i = 0; i < altMovies.size(); i++) {
            Movie m = altMovies.get(i);
            int s = altStarts.get(i);
            System.out.println((i + 1) + ". " + m.theatre
                    + " | Seats " + s + " to " + (s + size - 1)
                    + " | Rs." + String.format("%.2f", baseAmount(m, seatRange(s, size))));
        }

        int pick = readInt("Choose a theatre (0 = no thanks): ");

        if (pick >= 1 && pick <= altMovies.size()) {
            finalizeBooking(altMovies.get(pick - 1), seatRange(altStarts.get(pick - 1), size));
        } else if (pick == 0) {
            System.out.println("Okay, you can choose seats manually using normal booking.");
        } else {
            System.out.println("Invalid option!");
        }
    }

    
    public static ArrayList<Integer> seatsOfBooking(Connection con, int bookingId) throws SQLException {

        ArrayList<Integer> seats = new ArrayList<>();

        try (PreparedStatement ps = con.prepareStatement(
                "SELECT seat_no FROM booking_seats WHERE booking_id = ? ORDER BY seat_no")) {

            ps.setInt(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    seats.add(rs.getInt("seat_no"));
                }
            }
        }

        return seats;
    }

    public static void bookingHistory() {

        boolean found = false;

        System.out.println("\n========== BOOKING HISTORY ==========");

        String sql = "SELECT b.id, b.amount, m.name, m.theatre FROM bookings b "
                + "JOIN movies m ON m.id = b.movie_id "
                + "WHERE b.username = ? ORDER BY b.id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, currentUser);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    int bid = rs.getInt("id");

                    System.out.println("Booking ID: " + bid
                            + " | Movie: " + rs.getString("name") + " (" + rs.getString("theatre") + ")"
                            + " | Seats: " + seatsOfBooking(con, bid)
                            + " | Amount: Rs." + String.format("%.2f", rs.getDouble("amount")));

                    found = true;
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return;
        }

        if (!found) {
            System.out.println("No booking history!");
        }
    }

    

    public static void cancelBooking() {

        int id = readInt("Enter Booking ID: ");

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                
                int movieId;

                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT movie_id FROM bookings WHERE id = ? AND username = ?")) {
                    ps.setInt(1, id);
                    ps.setString(2, currentUser);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            System.out.println("Booking not found!");
                            return;
                        }
                        movieId = rs.getInt("movie_id");
                    }
                }

                
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE seats SET is_booked = FALSE WHERE movie_id = ? "
                                + "AND seat_no IN (SELECT seat_no FROM booking_seats WHERE booking_id = ?)")) {
                    ps.setInt(1, movieId);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }

                
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE swap_requests SET status = 'CANCELLED (booking cancelled)' "
                                + "WHERE status = 'PENDING' AND (from_booking_id = ? OR to_booking_id = ?)")) {
                    ps.setInt(1, id);
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }

                
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM bookings WHERE id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }

                
                String nextUser = null;

                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT id, username FROM waiting_list WHERE movie_id = ? ORDER BY id LIMIT 1")) {
                    ps.setInt(1, movieId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            nextUser = rs.getString("username");

                            try (PreparedStatement del = con.prepareStatement(
                                    "DELETE FROM waiting_list WHERE id = ?")) {
                                del.setInt(1, rs.getInt("id"));
                                del.executeUpdate();
                            }
                        }
                    }
                }

                con.commit();

                System.out.println("Booking cancelled successfully!");

                if (nextUser != null) {
                    System.out.println("Next user in waiting list: " + nextUser);
                }

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }



    public static void viewWaitingList() {

        String sql = "SELECT w.username, m.name, m.theatre FROM waiting_list w "
                + "JOIN movies m ON m.id = w.movie_id ORDER BY w.id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.isBeforeFirst()) {
                System.out.println("Waiting list is empty.");
                return;
            }

            System.out.println("\n========== WAITING LIST ==========");

            while (rs.next()) {
                System.out.println(rs.getString("username") + " - "
                        + rs.getString("name") + " (" + rs.getString("theatre") + ")");
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }
}
