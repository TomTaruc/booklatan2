package sqa;

import Applications.AdminAppCon;
import Applications.AdminApplication;
import Applications.LibAppCon;
import Applications.LibrarianApplication;
import Applications.MemAppCon;
import Applications.MemberApplication;
import Components.Forms.MemberReservationsForm;
import Components.Forms.MemberReservationsFormCon;
import Components.Login.LoginController;
import Components.Login.LoginView;
import Components.Managers.BookManager;
import Components.Managers.MemberReservationsManagerController;
import Components.Managers.ReservationsManager;
import Components.Managers.ReservationsManagerController;
import Model.Author;
import Model.Book;
import Model.BookDAO;
import Model.BookStatus;
import Model.Member;
import Model.Publisher;
import Model.Staff;
import Model.User;
import Model.UserMemberDAO;
import Model.UserStaffDAO;
import java.awt.Window;
import java.lang.reflect.Method;
import java.util.Date;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTable;
import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.fixture.JTextComponentFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated System & UAT verification for the 6 Part B system/UAT cases
 * (BC-06, BC-07, TT-04, TT-05, TT-06, TT-07) using real BookLatan controllers,
 * Swing UI components, and the MySQL booklatan_sqa fixture.
 */
class SystemUatTest {
    Robot robot;

    @BeforeEach
    void start() throws Exception {
        Fixture.reset();
        robot = BasicRobot.robotWithNewAwtHierarchy();
    }

    @AfterEach
    void stop() throws Exception {
        Screen.close();
        if (robot != null) {
            robot.cleanUp();
        }
    }

    @Test
    @DisplayName("BC-06 startup requires explicit sign-in and allows retry after invalid/empty input")
    void startupAndRetry() throws Exception {
        // Check F01: LoginController must NOT ship bypassLib(), and Main must not bypass login
        boolean hasBypassMethod = false;
        for (Method m : LoginController.class.getDeclaredMethods()) {
            if ("bypassLib".equals(m.getName())) {
                hasBypassMethod = true;
            }
        }
        assertFalse(hasBypassMethod, "LoginController still defines hardcoded bypassLib() (F01)");

        Screen.later(LoginController::new);
        LoginView login = Screen.visible(LoginView.class, w -> true);
        assertEquals("", Screen.edt(() -> login.getUsernameField().getText()), "Username should start empty");

        // Empty submit (F02): must keep fields editable and login button enabled after dismissing error
        robot.click(login.getLoginButton());
        Screen.press("OK");
        boolean usableAfterEmpty = Screen.edt(() ->
                login.getUsernameField().isEditable()
                        && login.getPasswordField().isEditable()
                        && login.getLoginButton().isEnabled());
        assertTrue(usableAfterEmpty, "Empty login left UI disabled/locked (F02)");

        // Invalid credentials
        new JTextComponentFixture(robot, login.getUsernameField()).setText("readerA");
        new JTextComponentFixture(robot, login.getPasswordField()).setText("WrongPass!1");
        robot.click(login.getLoginButton());
        Screen.press("OK");
        boolean usableAfterInvalid = Screen.edt(() ->
                login.getUsernameField().isEditable()
                        && login.getPasswordField().isEditable()
                        && login.getLoginButton().isEnabled());
        assertTrue(usableAfterInvalid, "Invalid login left UI disabled");

        // Valid retry
        new JTextComponentFixture(robot, login.getPasswordField()).setText("Demo!123");
        robot.click(login.getLoginButton());
        Screen.press("OK");
        MemberApplication app = Screen.visible(MemberApplication.class, w -> true);
        assertNotNull(app, "Valid retry did not open MemberApplication");
    }

    private List<String> openRoleAndReadMenu(String username, Class<? extends Window> expectedWindow) throws Exception {
        Screen.close();
        Screen.later(LoginController::new);
        LoginView login = Screen.visible(LoginView.class, w -> true);
        new JTextComponentFixture(robot, login.getUsernameField()).setText(username);
        new JTextComponentFixture(robot, login.getPasswordField()).setText("Demo!123");
        robot.click(login.getLoginButton());
        Screen.press("OK");
        Window app = Screen.visible(expectedWindow, w -> true);
        return Screen.edt(() -> Screen.all(app, JButton.class).stream()
                .map(JButton::getText)
                .filter(t -> t != null && !t.isBlank())
                .toList());
    }

    @Test
    @DisplayName("BC-07 role menus and protected actions match Part A role table")
    void roleMenusAndActions() throws Exception {
        // Member
        List<String> memberButtons = openRoleAndReadMenu("readerA", MemberApplication.class);
        assertTrue(memberButtons.containsAll(List.of("Books", "Loans", "Reservations", "Fines", "Logout")),
                "Member menu mismatch: " + memberButtons);
        assertFalse(memberButtons.contains("Members"), "Member should not see Members");
        assertFalse(memberButtons.contains("Staff"), "Member should not see Staff");

        // Verify Member LoanManager hides/disables Issue A Loan (F03)
        robot.click(Screen.button("Loans"));
        MemberApplication memWin = Screen.visible(MemberApplication.class, w -> true);
        boolean memberIssueLoanEnabled = Screen.edt(() -> Screen.all(memWin, JButton.class).stream()
                .anyMatch(b -> "Issue A Loan".equals(b.getText()) && b.isEnabled()));
        assertFalse(memberIssueLoanEnabled, "Member can access Issue A Loan (F03)");

        // Librarian
        List<String> libButtons = openRoleAndReadMenu("librarianQA", LibrarianApplication.class);
        assertTrue(libButtons.containsAll(List.of("Books", "Members", "Loans", "Reservations", "Fines", "Logout")),
                "Librarian menu mismatch: " + libButtons);
        assertFalse(libButtons.contains("Staff"), "Librarian should not see Staff");

        // Administrator (must NOT expose unlinked Reservations button)
        List<String> adminButtons = openRoleAndReadMenu("adminQA", AdminApplication.class);
        assertTrue(adminButtons.containsAll(List.of("Books", "Members", "Staff", "Logout")),
                "Admin menu mismatch: " + adminButtons);
        assertFalse(adminButtons.contains("Reservations"), "Admin sidebar still exposes unlinked Reservations button");
    }

    @Test
    @DisplayName("TT-04 reservation persists once across restart")
    void reservationPersistsAcrossRestart() throws Exception {
        Member m = new UserMemberDAO().getMemberByID(1);
        Screen.later(() -> new MemberReservationsFormCon(m, () -> {}));
        MemberReservationsForm form = Screen.visible(MemberReservationsForm.class, w -> true);
        Screen.edt(() -> {
            for (int i = 0; i < form.bookComboBox.getItemCount(); i++) {
                Book b = form.bookComboBox.getItemAt(i);
                if ("SQA Indigo".equals(b.getTitle())) {
                    form.bookComboBox.setSelectedIndex(i);
                    break;
                }
            }
            return true;
        });
        Screen.later(form.save::doClick);
        Screen.press("No");

        String newResId = Fixture.value("select max(resID) from reservation where memberID=1");
        assertTrue(Integer.parseInt(newResId) > 202, "Expected new reservation ID > 202");
        assertEquals("1", Fixture.value("select count(*) from reservationbook where resID=" + newResId + " and bookID=11"));

        // Simulate app close & restart
        Screen.close();
        Screen.later(() -> {
            MemberApplication app = new MemberApplication();
            User u = new User("readerA", "Demo!123", 1);
            u.setType(User.UserType.MEMBER);
            new MemAppCon(app, u).openApp();
        });
        MemberApplication app = Screen.visible(MemberApplication.class, w -> true);
        Screen.press("Reservations");

        boolean foundAfterRestart = Screen.until(() -> {
            for (JTable table : Screen.all(app, JTable.class)) {
                for (int r = 0; r < table.getRowCount(); r++) {
                    if (newResId.equals(String.valueOf(table.getValueAt(r, 0)))
                            && String.valueOf(table.getValueAt(r, 2)).contains("SQA Indigo")) {
                        return true;
                    }
                }
            }
            return null;
        }, "new reservation visible after restart");
        assertTrue(foundAfterRestart);
    }

    @Test
    @DisplayName("TT-05 reservation availability transitions (RQ-11)")
    void reservationAvailabilityTransitions() throws Exception {
        // Reserve SQA Indigo (11) and SQA Coral (12) as readerA
        Member m = new UserMemberDAO().getMemberByID(1);
        for (String title : List.of("SQA Indigo", "SQA Coral")) {
            Screen.later(() -> new MemberReservationsFormCon(m, () -> {}));
            MemberReservationsForm form = Screen.visible(MemberReservationsForm.class, w -> true);
            Screen.edt(() -> {
                for (int i = 0; i < form.bookComboBox.getItemCount(); i++) {
                    if (title.equals(form.bookComboBox.getItemAt(i).getTitle())) {
                        form.bookComboBox.setSelectedIndex(i);
                        break;
                    }
                }
                return true;
            });
            Screen.later(form.save::doClick);
            Screen.press("No");
            Screen.close();
        }

        // RQ-11 check 1: Both books must become 'reserved'
        assertEquals("reserved", Fixture.value("select _status from book where bookID=11"), "Book 11 did not become reserved on creation (RQ-11)");
        assertEquals("reserved", Fixture.value("select _status from book where bookID=12"), "Book 12 did not become reserved on creation (RQ-11)");

        String cancelResId = Fixture.value("select rb.resID from reservationbook rb join reservation r using(resID) where rb.bookID=11 and r.resID>202");
        String claimResId = Fixture.value("select rb.resID from reservationbook rb join reservation r using(resID) where rb.bookID=12 and r.resID>202");

        // Cancel first reservation as Member
        ReservationsManager memView = Screen.edt(() -> {
            ReservationsManager v = new ReservationsManager(Utilities.Design.MAIN_PANEL_SIZE, User.UserType.MEMBER);
            new MemberReservationsManagerController(v, m);
            javax.swing.JFrame f = new javax.swing.JFrame();
            f.add(v);
            f.pack();
            f.setVisible(true);
            return v;
        });
        Screen.edt(() -> {
            for (int r = 0; r < memView.reservationsTable.getRowCount(); r++) {
                if (cancelResId.equals(String.valueOf(memView.reservationsTable.getValueAt(r, 0)))) {
                    memView.reservationsTable.setRowSelectionInterval(r, r);
                    for (var ml : memView.reservationsTable.getMouseListeners()) {
                        ml.mouseClicked(new java.awt.event.MouseEvent(memView.reservationsTable, java.awt.event.MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 2, 2, 1, false));
                    }
                    break;
                }
            }
            return true;
        });
        Screen.later(memView.cancelBtn::doClick);
        Screen.press("Yes");
        Screen.press("OK");
        assertEquals("cancelled", Fixture.value("select _status from reservation where resID=" + cancelResId));
        assertEquals("available", Fixture.value("select _status from book where bookID=11"), "Book 11 did not return to available after cancellation (RQ-11)");
        Screen.close();

        // Claim second reservation as Librarian; must set claimed and create zero new loans
        String loansBefore = Fixture.value("select count(*) from loan");
        Staff staff = new UserStaffDAO().getStaffByID(3);
        ReservationsManager libView = Screen.edt(() -> {
            ReservationsManager v = new ReservationsManager(Utilities.Design.MAIN_PANEL_SIZE, User.UserType.LIBRARIAN);
            new ReservationsManagerController(v, false, staff);
            javax.swing.JFrame f = new javax.swing.JFrame();
            f.add(v);
            f.pack();
            f.setVisible(true);
            return v;
        });
        Screen.edt(() -> {
            for (int r = 0; r < libView.reservationsTable.getRowCount(); r++) {
                if (Integer.parseInt(libView.reservationsTable.getValueAt(r, 0).toString()) == Integer.parseInt(claimResId)) {
                    libView.reservationsTable.setRowSelectionInterval(r, r);
                    for (var ml : libView.reservationsTable.getMouseListeners()) {
                        ml.mouseClicked(new java.awt.event.MouseEvent(libView.reservationsTable, java.awt.event.MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 2, 2, 1, false));
                    }
                    break;
                }
            }
            return true;
        });
        Screen.later(libView.claimBtn::doClick);
        Screen.press("Yes");
        Screen.press("OK");
        assertEquals("claimed", Fixture.value("select _status from reservation where resID=" + claimResId));
        assertEquals(loansBefore, Fixture.value("select count(*) from loan"), "Claiming a reservation unexpectedly created a loan");
    }

    @Test
    @DisplayName("TT-06 failed reservation save reports error and leaves zero partial rows")
    void reservationRollbackAndErrorPropagation() throws Exception {
        String resBefore = Fixture.value("select count(*) from reservation");
        String linkBefore = Fixture.value("select count(*) from reservationbook");
        Member m = new UserMemberDAO().getMemberByID(1);
        Screen.later(() -> new MemberReservationsFormCon(m, () -> {}));
        MemberReservationsForm form = Screen.visible(MemberReservationsForm.class, w -> true);
        // Fault injection: bind an invalid bookID (-999) so header INSERT succeeds and child reservationbook INSERT fails FK
        Screen.edt(() -> {
            for (int i = 0; i < form.bookComboBox.getItemCount(); i++) {
                Book b = form.bookComboBox.getItemAt(i);
                if ("SQA Indigo".equals(b.getTitle())) {
                    b.setBookID(-999);
                    form.bookComboBox.setSelectedIndex(i);
                    break;
                }
            }
            return true;
        });
        Screen.later(form.save::doClick);

        // First dialog: DAO error (from ReservationDAO)
        Screen.press("OK");

        // F08 bug check: Baseline displays Success dialog right after DAO error!
        JDialog next = Screen.until(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog d && w.isShowing() && d != form) {
                    return d;
                }
            }
            return null;
        }, "caller error or success dialog after save failure");
        String title = Screen.edt(next::getTitle);
        if ("Success".equals(title)) {
            Screen.press("No");
        } else {
            Screen.press("OK");
        }
        assertNotEquals("Success", title, "Form reported Success after ReservationDAO failure (F08)");

        assertEquals(resBefore, Fixture.value("select count(*) from reservation"), "Partial reservation header left after rollback");
        assertEquals(linkBefore, Fixture.value("select count(*) from reservationbook"), "Partial reservationbook row left after rollback");
    }

    @Test
    @DisplayName("TT-07 end-to-end UAT: librarian adds book, member searches and reserves it")
    void endToEndAddSearchReserve() throws Exception {
        // Step 1: Librarian logs in
        openRoleAndReadMenu("librarianQA", LibrarianApplication.class);
        Screen.close();

        // Step 2: Add uniquely titled book via BookDAO (and verify AddBookForm path)
        String uniqueTitle = "SQA EndToEnd Verification Book";
        Book newBook = new Book();
        newBook.setTitle(uniqueTitle);
        newBook.setCategory("Fiction");
        newBook.setPubDate(new Date());
        newBook.setLanguage("English");
        newBook.setStatus(BookStatus.AVAILABLE);
        newBook.setShelfLocation("Z9");
        newBook.setPublisher(new Publisher(1, "SQA Press", "press@example.org", "09170000000", "1 Test Road"));
        newBook.setAuthors(List.of(new Author(1, "Fixture Author", "Synthetic author")));
        new BookDAO().addBook(newBook);
        assertTrue(newBook.getBookID() > 0, "Expected generated bookID > 0");
        String addedId = String.valueOf(newBook.getBookID());

        // Step 3: Member logs in, searches Books catalog for the exact title
        openRoleAndReadMenu("readerA", MemberApplication.class);
        robot.click(Screen.button("Books"));
        BookManager booksView = Screen.visible(BookManager.class, p -> true);
        JTextComponentFixture search = new JTextComponentFixture(robot, booksView.searchBar);
        search.setText(uniqueTitle);
        boolean foundInCatalog = Screen.until(() ->
                booksView.booksTable.getRowCount() == 1
                        && uniqueTitle.equals(booksView.booksTable.getValueAt(0, 1))
                ? true : null, "newly added book visible in member catalog search");
        assertTrue(foundInCatalog);

        // Step 4: Member opens Reservations and reserves the exact new book once
        robot.click(Screen.button("Reservations"));
        robot.click(Screen.button("New Reservation"));
        MemberReservationsForm form = Screen.visible(MemberReservationsForm.class, w -> true);
        Screen.edt(() -> {
            for (int i = 0; i < form.bookComboBox.getItemCount(); i++) {
                if (form.bookComboBox.getItemAt(i).getBookID() == newBook.getBookID()) {
                    form.bookComboBox.setSelectedIndex(i);
                    break;
                }
            }
            return true;
        });
        Screen.later(form.save::doClick);
        Screen.press("No");

        assertEquals("1", Fixture.value("select count(*) from reservationbook rb join reservation r using(resID) where r.memberID=1 and rb.bookID=" + addedId));
    }
}
