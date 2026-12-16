package movie.domain;

import java.time.LocalDateTime;

/**
 * A screening of a movie: date and time, hall, ticket price and seats.
 * Stored in table proiectii.
 */
public class Screening extends Entity<Long> {
    private Movie movie;
    private LocalDateTime dateTime;
    private String hall;
    private double price;
    private int capacity;
    private int freeSeats;

    public Screening(Movie movie, LocalDateTime dateTime, String hall, double price, int capacity) {
        this.movie = movie;
        this.dateTime = dateTime;
        this.hall = hall;
        this.price = price;
        this.capacity = capacity;
        this.freeSeats = capacity;   // a new screening has all seats free
    }

    public Movie getMovie() {
        return movie;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getHall() {
        return hall;
    }

    public double getPrice() {
        return price;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getFreeSeats() {
        return freeSeats;
    }

    public void setFreeSeats(int freeSeats) {
        this.freeSeats = freeSeats;
    }

    /**
     * @return the number of tickets sold (capacity - free seats)
     */
    public int getSoldTickets() {
        return capacity - freeSeats;
    }

    /**
     * @return true if there are no free seats left
     */
    public boolean isSoldOut() {
        return freeSeats == 0;
    }

    @Override
    public String toString() {
        return "Screening{id=" + id +
                ", movie=" + (movie == null ? null : movie.getTitle()) +
                ", dateTime=" + dateTime +
                ", hall='" + hall + '\'' +
                ", price=" + price +
                ", freeSeats=" + freeSeats + "/" + capacity +
                '}';
    }
}
