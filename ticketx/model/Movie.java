package ticketx.model;


import java.util.HashMap;

public class Movie {
    public int id;
    public String name, theatre, genre, language;
    public double price;
    public int totalSeats;
    public boolean weekend;

    public HashMap<Integer, Boolean> seats = new HashMap<>();

    public Movie(int id, String name, String theatre, String genre, String language,
                 double price, int totalSeats, boolean weekend) {

        this.id = id;
        this.name = name;
        this.theatre = theatre;
        this.genre = genre;
        this.language = language;
        this.price = price;
        this.totalSeats = totalSeats;
        this.weekend = weekend;

        for (int i = 1; i <= totalSeats; i++) {
            seats.put(i, false);
        }
    }

    public String label() {
        return name + " (" + theatre + ")";
    }
}