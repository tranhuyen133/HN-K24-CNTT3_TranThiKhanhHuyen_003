package refactoring;

import java.util.List;

public class DiscountResolver {
    private final List<DiscountStrategy> strategies;

    public DiscountResolver(List<DiscountStrategy> strategies) {
        this.strategies = strategies;
    }

    public double apply(double total, String code) {
        if (code == null) return total;
        return strategies.stream()
                .filter(d -> d.appliesTo(code))
                .findFirst()
                .orElse(new NoDiscount())
                .apply(total);
    }
}
