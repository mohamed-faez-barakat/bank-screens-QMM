package qmm;
import java.math.BigDecimal;
import java.sql.*;
import java.util.concurrent.*;
public class BankingIntegrationTest {
    static final String FIXTURE_PASSWORD = "fixture-only-passphrase";
    static void check(boolean b, String m) { if (!b) throw new AssertionError(m); }
    static BigDecimal money(String value) { return BankingService.parseAmount(value); }
    static int create(String name, String balance) throws SQLException {
        try(Connection c=Database.open(); PreparedStatement s=c.prepareStatement(
          "INSERT INTO users(first_name,last_name,email,username,password,country,role,balance,points) VALUES ('Demo','User',?,?,?,'Jordan','user',?,0)",Statement.RETURN_GENERATED_KEYS)) {
            s.setString(1,name+"@example.invalid");s.setString(2,name);s.setString(3,PasswordSecurity.hash(FIXTURE_PASSWORD));s.setBigDecimal(4,new BigDecimal(balance));s.executeUpdate();
            try(ResultSet r=s.getGeneratedKeys()){check(r.next(),"Missing ID");return r.getInt(1);}
        }
    }
    static void balance(int id,String value) throws SQLException {
        try(Connection c=Database.open();PreparedStatement s=c.prepareStatement("SELECT balance FROM users WHERE id=?")){
            s.setInt(1,id);try(ResultSet r=s.executeQuery()){check(r.next()&&r.getBigDecimal(1).compareTo(new BigDecimal(value))==0,"Incorrect fixture balance");}
        }
    }
    interface Work { void run() throws Exception; }
    static void reject(Work w) throws Exception {
        try{w.run();throw new AssertionError("Unexpected success");}catch(BankingService.Rejected expected){}
    }
    static String storedPassword(int id) throws SQLException {
        try(Connection c=Database.open(); PreparedStatement s=c.prepareStatement("SELECT password FROM users WHERE id=?")){
            s.setInt(1,id);try(ResultSet r=s.executeQuery()){check(r.next(),"Missing legacy account");return r.getString(1);}
        }
    }
    static void checkLegacyAuthentication(int id) throws SQLException {
        try(Connection c=Database.open()) {
            String stored=storedPassword(id);
            check(!PasswordSecurity.verifyAndUpgrade(c,id,"wrong-fixture-password",stored),"Wrong legacy password accepted");
            check(!PasswordSecurity.verifyAndUpgrade(c,id,FIXTURE_PASSWORD.toUpperCase(java.util.Locale.ROOT),stored),"Legacy password was not case sensitive");
            check(storedPassword(id).equals(stored),"Wrong login changed password");
            check(PasswordSecurity.verifyAndUpgrade(c,id,FIXTURE_PASSWORD,stored),"Legacy credential failed");
            String hash=storedPassword(id);
            check(!hash.equals(stored)&&PasswordSecurity.verify(FIXTURE_PASSWORD,hash),"Legacy credential not upgraded");
            check(PasswordSecurity.verifyAndUpgrade(c,id,FIXTURE_PASSWORD,hash),"Existing hashed login failed");
            check(!PasswordSecurity.verifyAndUpgrade(c,id,hash,hash),"Hash accepted as password");
            check(!PasswordSecurity.verifyAndUpgrade(c,id,FIXTURE_PASSWORD,stored),"Stale legacy value overwrote migrated password");
            balance(id,"100");
        }
    }
    public static void main(String[] args) throws Exception {
        check("true".equals(System.getenv("QMM_TEST_DATABASE")),"Disposable-test flag required");
        int a=create("fixture_alice","100"),b=create("fixture_bob","50");
        // Simulate a pre-existing demo account without removing or recreating it.
        try (Connection c = Database.open(); PreparedStatement s = c.prepareStatement("UPDATE users SET password=? WHERE id=?")) {
            s.setString(1, FIXTURE_PASSWORD); s.setInt(2,a); check(s.executeUpdate()==1,"Legacy fixture missing");
        }
        checkLegacyAuthentication(a);
        BankingService.deposit(a,money("10.125"));balance(a,"110.125");
        BankingService.withdraw(a,money("5.125"));balance(a,"105");
        BankingService.transfer(a,"fixture_bob",money("15"));balance(a,"90");balance(b,"65");
        reject(()->BankingService.transfer(a,"FIXTURE_ALICE",money("1")));
        reject(()->BankingService.withdraw(a,money("91")));
        reject(()->BankingService.transfer(a,"missing_user",money("1")));
        try(Connection c=Database.open();Statement s=c.createStatement()){
            s.execute("CREATE TRIGGER fixture_reject_ledger BEFORE INSERT ON transactions FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='fixture failure'");
        }
        try{
            try{BankingService.transfer(a,"fixture_bob",money("10"));throw new AssertionError("Expected failure");}catch(SQLException expected){}
            balance(a,"90");balance(b,"65");
        }finally{try(Connection c=Database.open();Statement s=c.createStatement()){s.execute("DROP TRIGGER fixture_reject_ledger");}}
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try{
            CountDownLatch start=new CountDownLatch(1);
            Callable<Boolean> action=()->{start.await();try{BankingService.withdraw(a,money("60"));return true;}catch(BankingService.Rejected expected){return false;}};
            Future<Boolean> one=pool.submit(action),two=pool.submit(action);start.countDown();
            check(one.get(30,TimeUnit.SECONDS)!=two.get(30,TimeUnit.SECONDS),"Expected exactly one withdrawal");
            balance(a,"30");balance(b,"65");
        }finally{pool.shutdownNow();}
        // Leave a legacy fixture for the separate, actual JavaFX login regression.
        try (Connection c=Database.open();PreparedStatement s=c.prepareStatement("UPDATE users SET password=? WHERE id=?")) {
            s.setString(1,FIXTURE_PASSWORD);s.setInt(2,a);check(s.executeUpdate()==1,"UI fixture missing");
        }
        System.out.println("PASS: legacy credential upgrade, database transaction consistency, rollback and concurrent withdrawals");
    }
}
