package ticketx.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import ticketx.data.DBConnection;

import static ticketx.data.DataStore.*;
import static ticketx.service.BookingService.seatsOfBooking;
import static ticketx.util.InputUtil.*;

public class SwapService {

    

    public static void sendSwapRequest() {

        try (Connection con = DBConnection.getConnection()) {

    
            boolean has = false;
            System.out.println("\nYour bookings:");

            String mySql = "SELECT b.id, m.name, m.theatre FROM bookings b "
                    + "JOIN movies m ON m.id = b.movie_id WHERE b.username = ? ORDER BY b.id";

            try (PreparedStatement ps = con.prepareStatement(mySql)) {
                ps.setString(1, currentUser);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        System.out.println("Booking ID: " + rs.getInt("id")
                                + " | " + rs.getString("name") + " (" + rs.getString("theatre") + ")"
                                + " | Seats: " + seatsOfBooking(con, rs.getInt("id")));
                        has = true;
                    }
                }
            }

            if (!has) {
                System.out.println("You have no bookings to swap.");
                return;
            }

            
            int bid = readInt("Enter your Booking ID: ");
            int movieId;

            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT movie_id FROM bookings WHERE id = ? AND username = ?")) {
                ps.setInt(1, bid);
                ps.setString(2, currentUser);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Booking not found!");
                        return;
                    }
                    movieId = rs.getInt("movie_id");
                }
            }

            
            int mySeat = readInt("Which of your seats do you want to give away? ");

            if (!seatsOfBooking(con, bid).contains(mySeat)) {
                System.out.println("That seat is not in your booking!");
                return;
            }

            
            String other = readLine("Enter the username of the person to swap with: ");

            if (other.equals(currentUser)) {
                System.out.println("You cannot swap with yourself!");
                return;
            }

            try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
                ps.setString(1, other);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("User not found!");
                        return;
                    }
                }
            }

            
            boolean otherHas = false;
            System.out.println("\nSeats held by " + other + " for this show:");

            String otherSql = "SELECT id FROM bookings WHERE username = ? AND movie_id = ? ORDER BY id";

            try (PreparedStatement ps = con.prepareStatement(otherSql)) {
                ps.setString(1, other);
                ps.setInt(2, movieId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        System.out.println("Seats: " + seatsOfBooking(con, rs.getInt("id")));
                        otherHas = true;
                    }
                }
            }

            if (!otherHas) {
                System.out.println(other + " has no booking for this show.");
                return;
            }

            
            int theirSeat = readInt("Which of their seats do you want? ");
            int theirBooking = -1;

            String findSql = "SELECT b.id FROM bookings b JOIN booking_seats s ON s.booking_id = b.id "
                    + "WHERE b.username = ? AND b.movie_id = ? AND s.seat_no = ?";

            try (PreparedStatement ps = con.prepareStatement(findSql)) {
                ps.setString(1, other);
                ps.setInt(2, movieId);
                ps.setInt(3, theirSeat);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        theirBooking = rs.getInt("id");
                    }
                }
            }

            if (theirBooking == -1) {
                System.out.println("That seat does not belong to " + other + " for this show!");
                return;
            }

            
            String dupSql = "SELECT 1 FROM swap_requests WHERE status = 'PENDING' AND from_user = ? "
                    + "AND to_user = ? AND from_seat = ? AND to_seat = ? AND movie_id = ?";

            try (PreparedStatement ps = con.prepareStatement(dupSql)) {
                ps.setString(1, currentUser);
                ps.setString(2, other);
                ps.setInt(3, mySeat);
                ps.setInt(4, theirSeat);
                ps.setInt(5, movieId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("You already sent this request!");
                        return;
                    }
                }
            }

            
            String insSql = "INSERT INTO swap_requests "
                    + "(from_user, to_user, movie_id, from_booking_id, from_seat, to_booking_id, to_seat) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = con.prepareStatement(insSql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, currentUser);
                ps.setString(2, other);
                ps.setInt(3, movieId);
                ps.setInt(4, bid);
                ps.setInt(5, mySeat);
                ps.setInt(6, theirBooking);
                ps.setInt(7, theirSeat);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    System.out.println("Swap request #" + keys.getInt(1) + " sent to " + other
                            + ". They can accept it from their menu.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    

    public static void respondToSwapRequests() {

        try (Connection con = DBConnection.getConnection()) {

            System.out.println("\n========== INCOMING SWAP REQUESTS ==========");

            ArrayList<Integer> incomingIds = new ArrayList<>();

            String listSql = "SELECT r.id, r.from_user, r.from_seat, r.to_seat, m.name, m.theatre "
                    + "FROM swap_requests r JOIN movies m ON m.id = r.movie_id "
                    + "WHERE r.to_user = ? AND r.status = 'PENDING' ORDER BY r.id";

            try (PreparedStatement ps = con.prepareStatement(listSql)) {
                ps.setString(1, currentUser);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        System.out.println("Request #" + rs.getInt("id")
                                + " from " + rs.getString("from_user")
                                + " | " + rs.getString("name") + " (" + rs.getString("theatre") + ")"
                                + " | They give seat " + rs.getInt("from_seat")
                                + " <-> You give seat " + rs.getInt("to_seat"));
                        incomingIds.add(rs.getInt("id"));
                    }
                }
            }

            if (incomingIds.isEmpty()) {
                System.out.println("No pending swap requests.");
                return;
            }

            int id = readInt("Enter request ID to respond (0 = back): ");

            if (id == 0) {
                return;
            }

            if (!incomingIds.contains(id)) {
                System.out.println("Invalid request ID!");
                return;
            }

            String ans = readLine("Accept this swap? (yes/no): ");

            if (!ans.equalsIgnoreCase("yes")) {
                setStatus(con, id, "REJECTED");
                System.out.println("Swap request rejected.");
                return;
            }

            
            int fromBooking = 0, toBooking = 0, fromSeat = 0, toSeat = 0;
            boolean bookingsExist = true;

            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT from_booking_id, to_booking_id, from_seat, to_seat FROM swap_requests WHERE id = ?")) {
                ps.setInt(1, id);

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    fromBooking = rs.getInt("from_booking_id");
                    if (rs.wasNull()) bookingsExist = false;
                    toBooking = rs.getInt("to_booking_id");
                    if (rs.wasNull()) bookingsExist = false;
                    fromSeat = rs.getInt("from_seat");
                    toSeat = rs.getInt("to_seat");
                }
            }

            con.setAutoCommit(false);

            try {
                
                boolean valid = bookingsExist
                        && holdsSeat(con, fromBooking, fromSeat)
                        && holdsSeat(con, toBooking, toSeat);

                if (!valid) {
                    setStatus(con, id, "CANCELLED (seats changed)");
                    con.commit();
                    System.out.println("This request is no longer valid (booking cancelled or seats changed).");
                    return;
                }

                
                String moveSql = "UPDATE booking_seats SET booking_id = ? WHERE booking_id = ? AND seat_no = ?";

                try (PreparedStatement ps = con.prepareStatement(moveSql)) {
                    ps.setInt(1, toBooking);
                    ps.setInt(2, fromBooking);
                    ps.setInt(3, fromSeat);
                    ps.executeUpdate();

                    ps.setInt(1, fromBooking);
                    ps.setInt(2, toBooking);
                    ps.setInt(3, toSeat);
                    ps.executeUpdate();
                }

                setStatus(con, id, "ACCEPTED");
                con.commit();

                System.out.println("Swap successful!");
                System.out.println("Your new seats: " + seatsOfBooking(con, toBooking));

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private static boolean holdsSeat(Connection con, int bookingId, int seat) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM booking_seats WHERE booking_id = ? AND seat_no = ?")) {
            ps.setInt(1, bookingId);
            ps.setInt(2, seat);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void setStatus(Connection con, int id, String status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE swap_requests SET status = ? WHERE id = ?")) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    

    public static void viewMySwapRequests() {

        boolean found = false;

        System.out.println("\n========== MY SWAP REQUESTS ==========");

        String sql = "SELECT r.id, r.to_user, r.from_seat, r.to_seat, r.status, m.name, m.theatre "
                + "FROM swap_requests r JOIN movies m ON m.id = r.movie_id "
                + "WHERE r.from_user = ? ORDER BY r.id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, currentUser);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.println("Request #" + rs.getInt("id")
                            + " to " + rs.getString("to_user")
                            + " | " + rs.getString("name") + " (" + rs.getString("theatre") + ")"
                            + " | Seat " + rs.getInt("from_seat") + " <-> Seat " + rs.getInt("to_seat")
                            + " | Status: " + rs.getString("status"));
                    found = true;
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return;
        }

        if (!found) {
            System.out.println("You have not sent any swap requests.");
        }
    }
}
