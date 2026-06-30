package refactoring;

public class StudentDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return "STUDENT".equals(code); }
    public double apply(double total) { return total * 0.9; }
}
