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
                    app.pswPassword.setText("incorrect-fixture-password");app.btnLogin.fire();
                    if(!"Login".equals(stage.getTitle()))throw new AssertionError("Invalid login accepted");
                    app.pswPassword.setText(BankingIntegrationTest.FIXTURE_PASSWORD);app.btnLogin.fire();
                    if(!"User Dashboard".equals(stage.getTitle()))throw new AssertionError("Valid login failed");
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
