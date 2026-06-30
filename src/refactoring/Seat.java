package refactoring;

public class Seat {
    private final String type;
    private final String code;

    public Seat(String type, String code) {
        this.type = type;
        this.code = code;
    }

    public String getType() { return type; }
    public String getCode() { return code; }
}
