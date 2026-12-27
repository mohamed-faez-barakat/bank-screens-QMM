package qmm;
import java.math.BigDecimal;
public class BankingAmountTest {
    public static void main(String[] args) {
        for (String input : new String[]{"", "NaN", "Infinity", "-1", "0", "0.0001", "1000000001", "not a number"}) {
            try { BankingService.parseAmount(input); throw new AssertionError("Accepted " + input); }
            catch (IllegalArgumentException expected) {}
        }
        if (!BankingService.parseAmount("1.234").equals(new BigDecimal("1.234"))
                || !BankingService.parseAmount("1.2").equals(new BigDecimal("1.200")))
            throw new AssertionError("Valid amounts are not preserved");
        System.out.println("PASS: exact decimal amounts and malformed/negative/non-finite/over-limit rejection.");
    }
}
