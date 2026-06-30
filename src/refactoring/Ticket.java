package refactoring;

import java.util.List;

public class Ticket {
    private final User user;
    private final ShowTime show;
    private final List<Seat> seats;
    private final double total;

    public Ticket(User user, ShowTime show, List<Seat> seats, double total) {
        this.user = user;
        this.show = show;
        this.seats = seats;
        this.total = total;
    }

    public User getUser() { return user; }
    public ShowTime getShow() { return show; }
    public List<Seat> getSeats() { return seats; }
    public double getTotal() { return total; }
}
