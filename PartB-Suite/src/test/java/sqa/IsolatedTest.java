package sqa;
import java.sql.DriverManager;
import org.junit.jupiter.api.*;
class IsolatedTest {
    @BeforeAll static void fixture()throws Exception{
        if(!"jdbc:sqa:accounts".equals(System.getenv("DB_URL"))) throw new IllegalStateException("Set DB_URL=jdbc:sqa:accounts for this isolated test class");
        DriverManager.registerDriver(new IsolatedChecks.Accounts());
    }
    @Test @DisplayName("BC-01 valid roles") void roles(){IsolatedChecks.validRoles();}
    @Test @DisplayName("BC-02 invalid credentials") void invalid(){IsolatedChecks.rejectedInputs();}
    @Test @DisplayName("GD-02 overdue boundary") void boundary(){IsolatedChecks.overdue();}
}
