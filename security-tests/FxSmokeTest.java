package qmm;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.embed.swing.SwingFXUtils;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import java.io.File;
public class FxSmokeTest extends Application {
    @Override public void start(Stage stage){
        try{
            QMM app=new QMM();
            app.start(stage);
            PauseTransition delay=new PauseTransition(Duration.seconds(4));
            delay.setOnFinished(event->{
                try{
                    if(!"Login".equals(stage.getTitle()))throw new AssertionError("Login screen missing");
                    capture(stage,"qmm-login.png");
                    app.txtUserOrAdmin.setText("fixture_alice");app.cmbCountry.setValue("Jordan");
                    int fixtureId;
                    try(java.sql.Connection c=Database.open();java.sql.PreparedStatement s=c.prepareStatement("SELECT id FROM users WHERE username=?")){
                        s.setString(1,"fixture_alice");
                        try(java.sql.ResultSet r=s.executeQuery()){if(!r.next())throw new AssertionError("Missing UI fixture");fixtureId=r.getInt(1);}
                    }
                    if(!BankingIntegrationTest.FIXTURE_PASSWORD.equals(BankingIntegrationTest.storedPassword(fixtureId)))throw new AssertionError("Expected legacy fixture");
                    app.pswPassword.setText("incorrect-fixture-password");app.btnLogin.fire();
                    if(!"Login".equals(stage.getTitle()))throw new AssertionError("Invalid login accepted");
                    if(!BankingIntegrationTest.FIXTURE_PASSWORD.equals(BankingIntegrationTest.storedPassword(fixtureId)))throw new AssertionError("Invalid login changed legacy credential");
                    app.pswPassword.setText(BankingIntegrationTest.FIXTURE_PASSWORD);app.btnLogin.fire();
                    if(!"User Dashboard".equals(stage.getTitle()))throw new AssertionError("Valid login failed");
                    if(!PasswordSecurity.verify(BankingIntegrationTest.FIXTURE_PASSWORD,BankingIntegrationTest.storedPassword(fixtureId)))throw new AssertionError("UI login did not upgrade legacy credential");
                    BankingIntegrationTest.balance(fixtureId,"30");
                    capture(stage,"qmm-dashboard.png");stage.close();Platform.exit();
                }catch(Throwable e){e.printStackTrace();System.exit(1);}
            });
            delay.play();
        }catch(Throwable e){e.printStackTrace();System.exit(1);}
    }
    static void capture(Stage stage,String filename)throws Exception{
        new File("test-screenshots").mkdirs();
        stage.getScene().getRoot().applyCss();stage.getScene().getRoot().layout();
        ImageIO.write(SwingFXUtils.fromFXImage(stage.getScene().snapshot(null),null),"png",new File("test-screenshots",filename));
    }
    public static void main(String[] args){launch(args);}
}
