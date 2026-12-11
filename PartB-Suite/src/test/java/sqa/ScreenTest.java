package sqa;
import Components.Login.*;
import Applications.MemberApplication;
import Components.Managers.BookManager;
import java.util.*;
import javax.swing.*;
import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.fixture.JTextComponentFixture;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class ScreenTest {
    Robot robot;
    @BeforeEach void start()throws Exception{
        Fixture.reset();robot=BasicRobot.robotWithNewAwtHierarchy();Screen.later(LoginController::new);
    }
    @AfterEach void stop()throws Exception{Screen.close();if(robot!=null)robot.cleanUp();}
    void click(String label)throws Exception{robot.click(Screen.button(label));}
    void login(String username)throws Exception{
        LoginView login=Screen.visible(LoginView.class,w->true);
        new JTextComponentFixture(robot,login.getUsernameField()).setText(username);
        new JTextComponentFixture(robot,login.getPasswordField()).setText("Demo!123");
        click("Login");click("OK");Screen.visible(MemberApplication.class,w->true);
    }
    @Test @DisplayName("TT-01 matching and absent catalog search") void catalog()throws Exception{
        login("readerA");click("Books");
        BookManager books=Screen.visible(BookManager.class,p->true);
        JTextComponentFixture query=new JTextComponentFixture(robot,books.searchBar);
        query.setText("SQA Indigo");
        Screen.until(()->books.booksTable.getRowCount()==1 && "SQA Indigo".equals(books.booksTable.getValueAt(0,1))?true:null,"one matching title");
        query.setText("SQA Violet Missing");
        Screen.until(()->books.booksTable.getRowCount()==0?true:null,"empty search result");
    }
    void records(String menu,int id)throws Exception{
        click(menu);
        Screen.until(()->{
            for(java.awt.Window w:java.awt.Window.getWindows())if(w instanceof MemberApplication && w.isShowing())
                for(JTable table:Screen.all(w,JTable.class))if(table.getRowCount()==1){
                    try{if(Integer.parseInt(table.getValueAt(0,0).toString())==id)return true;}catch(NumberFormatException ignored){}
                }
            return null;
        },"only fixture record "+id+" in "+menu);
    }
    @Test @DisplayName("TT-02 member records across sign-out") void isolation()throws Exception{
        login("readerA");records("Loans",101);records("Reservations",201);records("Fines",301);
        click("Logout");click("Yes");login("readerB");
        records("Loans",102);records("Reservations",202);records("Fines",302);
    }
    @Test @DisplayName("TT-03 loan issuance control is unavailable to members") void memberAccess()throws Exception{
        login("readerA");records("Loans",101);
        MemberApplication app=Screen.visible(MemberApplication.class,w->true);
        boolean exposed=Screen.edt(()->Screen.all(app,JButton.class).stream().anyMatch(b->"Issue A Loan".equals(b.getText())&&b.isEnabled()));
        assertEquals("2",Fixture.value("select count(*) from loan"));
        assertFalse(exposed,"Member can access the loan issuance control");
    }
}
