package sqa;

import Components.Forms.*;
import Components.Managers.*;
import Model.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {
    @BeforeEach
    void reset() throws Exception {
        Fixture.reset();
    }

    @AfterEach
    void close() throws Exception {
        Screen.close();
    }

    @Test
    @DisplayName("BC-03 member add, edit and delete")
    void memberRecord() throws Exception {
        UserMemberDAO dao = new UserMemberDAO();
        Member m = new Member("newReader", "Demo!123");
        m.setName("Test Reader");
        m.setPhone("09170000005");
        m.setEmail("new@example.org");
        m.setAddress("Test Road");
        dao.addMember(m);
        int id = Integer.parseInt(Fixture.value("select memberID from member where email='new@example.org'"));
        m = dao.getMemberByID(id);
        assertEquals("Test Reader", m.getName());
        m.setName("Updated Reader");
        dao.updateMember(m);
        assertEquals("Updated Reader", dao.getMemberByID(id).getName());
        dao.deleteMember(m);
        assertNull(dao.getMemberByID(id));
        assertEquals("0", Fixture.value("select count(*) from users where userName='newReader'"));
    }

    @Test
    @DisplayName("BC-04 staff details persist")
    void staffFields() throws Exception {
        UserStaffDAO dao = new UserStaffDAO();
        Staff s = new Staff("staffQA", "Demo!123");
        for (int n = 1; n <= 2; n++) {
            s.setName("Test Staff " + n);
            s.setPhone("0917000000" + n);
            s.setEmail("staff" + n + "@example.org");
            s.setAddress("Road " + n);
            s.setUsername("staffQA" + n, true);
            s.setType(n == 1 ? User.UserType.LIBRARIAN : User.UserType.ADMIN);
            s.setDateHired(LocalDate.of(2020, 1, n));
            if (n == 1) {
                dao.addStaff(s);
            } else {
                dao.updateStaff(s);
            }
            int id = Integer.parseInt(Fixture.value("select staffID from StaffUser where userName='staffQA" + n + "'"));
            Staff actual = dao.getStaffByID(id);
            s.setStaffID(id);
            assertEquals(
                    List.of(s.getName(), s.getUsername(), s.getType(), s.getEmail(), s.getPhone(), s.getAddress(), s.getDateHired()),
                    List.of(actual.getName(), actual.getUsername(), actual.getType(), actual.getEmail(), actual.getPhone(), actual.getAddress(), actual.getDateHired()));
        }
    }

    @Test
    @DisplayName("BC-05 password edit via staff controller")
    void passwordEdit() throws Exception {
        Screen.later(() -> {
            StaffManager view = new StaffManager(new Dimension(1000, 750));
            new StaffManagerController(view);
            JFrame f = new JFrame();
            f.add(view);
            f.pack();
            f.setVisible(true);
            int row = 0;
            while (row < view.table.getRowCount() && Integer.parseInt(view.table.getValueAt(row, 0).toString()) != 3) {
                row++;
            }
            view.table.setRowSelectionInterval(row, row);
            for (MouseListener l : view.table.getMouseListeners()) {
                l.mouseClicked(new MouseEvent(view.table, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 2, 2, 1, false));
            }
            view.fields.get(7).setText("NewDemo!123");
            view.updateBtn.doClick();
        });
        Screen.press("OK");
        assertNotNull(AuthDAO.authenticateUser("librarianQA", "NewDemo!123"), "Updated staff password failed to authenticate (F04)");
        assertNull(AuthDAO.authenticateUser("librarianQA", "Demo!123"), "Old password still accepted after update (F04)");
    }

    @Test
    @DisplayName("GD-01 loan values and book link")
    void loanCreation() throws Exception {
        Loan l = new Loan();
        l.setMemberID(2);
        l.setIssueDate(LocalDate.now());
        l.setDueDate(LocalDate.now().plusDays(14));
        Book b = new BookDAO().getBookByID(11);
        new LoanDAO().addLoan(l, new ArrayList<>(List.of(b)));
        assertEquals("1", Fixture.value("select count(*) from loan l join loanbook b using(loanID) where b.bookID=11 and l.memberID=2 and l.dueDate='" + l.getDueDate() + "'"));
        assertEquals("loaned", Fixture.value("select _status from book where bookID=11"));
    }

    static void showLoan(String status, int delay) throws Exception {
        Fixture.exec("update loan set status='" + status + "',dueDate=DATE_SUB(CURDATE(), INTERVAL " + delay + " DAY) where loanID=101");
        Loan l = new LoanDAO().getLoan(101);
        Staff s = new UserStaffDAO().getStaffByID(3);
        Screen.later(() -> new LoanInformationCon(s, l, () -> {}));
    }

    @Test
    @DisplayName("GD-03 fine for 32 overdue days")
    void fineBoundary() throws Exception {
        showLoan("overdue", 32);
        Screen.press("Yes");
        JFormattedTextField amount = Screen.visible(JFormattedTextField.class, x -> x.getValue() instanceof Number);
        assertEquals(504.00, Screen.edt(() -> ((Number) amount.getValue()).doubleValue()), 0.001);
    }

    static void returned(String status) throws Exception {
        showLoan(status, status.equals("pending") ? -7 : 7);
        if (status.equals("overdue")) {
            Screen.press("No");
        }
        LoanInformationForm form = Screen.visible(LoanInformationForm.class, w -> true);
        Screen.press("Mark Returned");
        Screen.until(() -> !"Not yet returned".equals(form.returnDateField.getText()) ? true : null,
                "UI returnDateField update for status " + status);
        assertEquals(LocalDate.now().toString(), Fixture.value("select returnDate from loan where loanID=101"));
    }

    @Test
    @DisplayName("GD-04 pending return date")
    void pendingReturn() throws Exception {
        returned("pending");
    }

    @Test
    @DisplayName("GD-05 overdue and fined return dates")
    void nonPendingReturn() {
        assertAll(
                () -> returned("overdue"),
                () -> {
                    Screen.close();
                    Fixture.reset();
                    returned("fined");
                });
    }

    @Test
    @DisplayName("GD-06 linked fine updates the correct loan")
    void linkedFine() throws Exception {
        showLoan("overdue", 1);
        Screen.press("Yes");
        Screen.press("Save");
        Screen.press("OK");
        assertEquals("fined", Fixture.value("select lower(status) from loan where loanID=101"));
        assertEquals("pending", Fixture.value("select lower(status) from loan where loanID=102"));
        assertEquals("1", Fixture.value("select count(*) from fine where fineID not in(301,302) and memberID=1 and staffID=3 and amount=15.75"));
    }

    @Test
    @DisplayName("GD-07 delete loan and release books")
    void releaseBooks() throws Exception {
        showLoan("pending", -7);
        LoanInformationForm form = Screen.visible(LoanInformationForm.class, w -> true);
        Screen.press("Delete Loan");
        Screen.press("Yes");
        Screen.until(() -> !form.isShowing() ? true : null, "LoanInformationForm closed after deletion");
        assertEquals("0", Fixture.value("select count(*) from loan where loanID=101"));
        assertEquals("0", Fixture.value("select count(*) from loanbook where loanID=101"));
        assertEquals("available", Fixture.value("select _status from book where bookID=13"));
        assertEquals("1", Fixture.value("select count(*) from loan where loanID=102"));
    }
}
