package refactoring;

public class User {
    private final String fullName;
    private int points;

    public User(String fullName) {
        this.fullName = fullName;
    }

    public String getFullName() { return fullName; }
    public int getPoints() { return points; }
    public void addPoints(int points) { this.points += points; }
}
