package ticketx;


import ticketx.service.AuthService;
import ticketx.service.BookingService;
import ticketx.service.MovieService;
import ticketx.service.SwapService;
import static ticketx.util.InputUtil.*;

public class Main {

    public static void main(String[] args) {


        while (true) {

            System.out.println("\n================================");
            System.out.println("       TICKETX BOOKING SYSTEM");
            System.out.println("================================");

            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");

            int choice = readInt("Enter choice: ");

            if (choice == 1) {
                AuthService.register();
            }

            else if (choice == 2) {

                if (AuthService.login()) {

                    boolean loggedIn = true;

                    while (loggedIn) {

                        System.out.println("\n========== USER MENU ==========");
                        System.out.println("1.  Show All Movies");
                        System.out.println("2.  Search Movies");
                        System.out.println("3.  Movie Recommendations");
                        System.out.println("4.  Book Tickets");
                        System.out.println("5.  Group Booking (together seats)");
                        System.out.println("6.  Booking History");
                        System.out.println("7.  Cancel Booking");
                        System.out.println("8.  View Waiting List");
                        System.out.println("9.  Request Seat Swap");
                        System.out.println("10. Respond to Swap Requests");
                        System.out.println("11. My Swap Requests");
                        System.out.println("12. Logout");

                        int option = readInt("Enter choice: ");

                        switch (option) {

                            case 1:
                                MovieService.displayMovies();
                                break;

                            case 2:
                                MovieService.searchMovie();
                                break;

                            case 3:
                                MovieService.recommendMovies();
                                break;

                            case 4:
                                BookingService.bookTicket();
                                break;

                            case 5:
                                BookingService.groupBooking();
                                break;

                            case 6:
                                BookingService.bookingHistory();
                                break;

                            case 7:
                                BookingService.cancelBooking();
                                break;

                            case 8:
                                BookingService.viewWaitingList();
                                break;

                            case 9:
                                SwapService.sendSwapRequest();
                                break;

                            case 10:
                                SwapService.respondToSwapRequests();
                                break;

                            case 11:
                                SwapService.viewMySwapRequests();
                                break;

                            case 12:
                                loggedIn = false;
                                ticketx.data.DataStore.currentUser = "";
                                System.out.println("Logged out!");
                                break;

                            default:
                                System.out.println("Invalid option!");
                        }
                    }
                }
            }

            else if (choice == 3) {
                System.out.println("Thank you for using TicketX!");
                break;
            }

            else {
                System.out.println("Invalid choice!");
            }
        }

        close();
    }
}