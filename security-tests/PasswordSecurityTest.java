package qmm;
class PasswordSecurityTest {
    public static void main(String[] args) {
        String hash = PasswordSecurity.hash("demo password 1");
        String other = PasswordSecurity.hash("demo password 1");
        if (hash.equals(other) || hash.length() > 100 || !PasswordSecurity.verify("demo password 1", hash)
                || PasswordSecurity.verify("wrong", hash) || PasswordSecurity.verify("demo password 1", "demo password 1")
                || PasswordSecurity.verify("demo password 1", hash + "x")) throw new AssertionError("Password checks failed");
        for (double value : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0, -1, 1e10})
            if (PasswordSecurity.validAmount(value)) throw new AssertionError("Accepted invalid amount");
        if (!PasswordSecurity.validAmount(1.25)) throw new AssertionError("Rejected valid amount");
        System.out.println("PASS: salted hashing, password verification, legacy/malformed rejection, and invalid amounts");
    }
}
