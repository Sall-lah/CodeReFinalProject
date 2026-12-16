// Library - legacy loan + fine system.  javac Library.java && java Library
import java.util.*;

class Book {
    String title; String isbn; String author; int year; int copies; int available;
    Book(String title, String isbn, String author, int year, int copies){
        this.title=title; this.isbn=isbn; this.author=author; this.year=year; this.copies=copies; this.available=copies;
    }
}
class Member {
    String name; String type; String email; int finesPaid;
    List<String> borrowed = new ArrayList<>();
    Member(String name, String type, String email){ this.name=name; this.type=type; this.email=email; }
}
/**
 * Immutable value object representing a discrete library calendar day.
 * Replaces raw {@code int} day arithmetic so due-date advancement and overdue
 * clamping live in one domain type rather than scattered across services.
 */
final class LibraryDay {
    private final int dayNumber;

    /**
     * Creates a day marker at the specified calendar day index.
     */
    LibraryDay(int dayNumber) {
        this.dayNumber = dayNumber;
    }

    /**
     * Returns the numeric day index for display and reporting.
     */
    int dayNumber() {
        return dayNumber;
    }

    /**
     * Returns a new {@link LibraryDay} advanced by the given number of days.
     */
    LibraryDay plusDays(int days) {
        return new LibraryDay(dayNumber + days);
    }

    /**
     * Computes overdue days past {@code dueDate}, clamped at zero so early
     * returns never generate negative fines.
     */
    int daysLateAfter(LibraryDay dueDate) {
        return Math.max(0, dayNumber - dueDate.dayNumber);
    }

    /**
     * Returns true when this day is strictly past {@code other}.
     */
    boolean isAfter(LibraryDay other) {
        return dayNumber > other.dayNumber;
    }
}

class Loan {
    String isbn; String member; LibraryDay dueDate; boolean returned;
    Loan(String isbn, String member, LibraryDay dueDate){ this.isbn=isbn; this.member=member; this.dueDate=dueDate; }
}
public class Library {
    List<Book> books = new ArrayList<>();
    List<Member> members = new ArrayList<>();
    List<Loan> loans = new ArrayList<>();
    LibraryDay currentDay = new LibraryDay(0);

    /**
     * Advances the library clock to the given day number.
     */
    void advanceToDay(int dayNumber) {
        this.currentDay = new LibraryDay(dayNumber);
    }
    Book findBook(String isbn){ for (Book b : books) if (b.isbn.equals(isbn)) return b; return null; }
    Member findMember(String name){ for (Member m : members) if (m.name.equals(name)) return m; return null; }

    void borrow(String memberName, String isbn) {
        Member m = findMember(memberName);
        int limit; int period;
        if (m.type.equals("student")) { limit = 5; period = 14; }
        else if (m.type.equals("staff")) { limit = 20; period = 30; }
        else { limit = 2; period = 7; }
        if (m.borrowed.size() >= limit) { System.out.println(m.name + " hit limit " + limit); return; }
        Book b = findBook(isbn);
        if (b == null || b.available <= 0) { System.out.println("Unavailable: " + isbn); return; }
        b.available--; m.borrowed.add(isbn);
        LibraryDay dueDate = currentDay.plusDays(period);
        loans.add(new Loan(isbn, m.name, dueDate));
        System.out.println(m.name + " borrowed " + b.title + ", due day " + dueDate.dayNumber());
    }
    /**
     * Processes a book return, restores inventory, and delegates fine computation to
     * {@link #estimateFine(String, int)} so daily rates live in a single source of truth.
     */
    double returnBook(String memberName, String isbn) {
        Member m = findMember(memberName);
        Loan loan = null;
        for (Loan l : loans) if (l.isbn.equals(isbn) && l.member.equals(memberName) && !l.returned) loan = l;
        if (loan == null) { System.out.println("No loan"); return 0; }
        loan.returned = true;
        Book b = findBook(isbn); b.available++; m.borrowed.remove(isbn);
        int daysLate = currentDay.daysLateAfter(loan.dueDate);
        double fine = estimateFine(m.type, daysLate);
        m.finesPaid += (int) fine;
        System.out.println(m.name + " returned " + b.title + ", " + daysLate + " late, fine " + fine);
        return fine;
    }

    /**
     * Calculates the overdue fine for a given member type and number of late days.
     */
    double estimateFine(String memberType, int daysLate) {
        if (memberType.equals("student")) return daysLate * 1000;
        else if (memberType.equals("staff")) return daysLate * 500;
        else return daysLate * 2000;
    }
    void report() {
        System.out.println("-- report day " + currentDay.dayNumber() + " --");
        for (Member m : members) System.out.println(m.name + " holds " + m.borrowed.size() + ", fines " + m.finesPaid);
    }
    public static void main(String[] a) {
        if (a.length > 0 && "--test".equals(a[0])) {
            runAllTests();
            return;
        }
        Library lib = new Library();
        lib.books.add(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.books.add(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");
        lib.advanceToDay(20);
        lib.returnBook("Ana", "111");
        lib.report();
        System.out.println("Estimate staff 5 late: " + lib.estimateFine("staff", 5));
    }

    // ==================== CHARACTERIZATION TEST SUITE (Pure Java assert) ====================

    /**
     * Verifies that a student borrow applies the 14-day period, decrements available copies,
     * and records both the member's borrowed ISBN and the active loan.
     */
    static void testStudentBorrowWithinLimit() {
        Library lib = new Library();
        lib.books.add(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));
        lib.advanceToDay(5);

        lib.borrow("Ana", "111");

        assert lib.findBook("111").available == 1 : "Expected 1 copy left, but got " + lib.findBook("111").available;
        assert lib.findMember("Ana").borrowed.size() == 1 : "Expected 1 borrowed book, but got " + lib.findMember("Ana").borrowed.size();
        assert lib.loans.size() == 1 : "Expected 1 loan, but got " + lib.loans.size();
        assert lib.loans.get(0).dueDate.dayNumber() == 19 : "Expected dueDay 19, but got " + lib.loans.get(0).dueDate.dayNumber();
    }

    /**
     * Verifies that staff members receive a 30-day loan period and can exceed the student limit of 5.
     */
    static void testStaffBorrowWithinLimit() {
        Library lib = new Library();
        lib.members.add(new Member("Prof", "staff", "prof@mail.com"));
        for (int i = 1; i <= 6; i++) {
            String isbn = "ISBN-" + i;
            lib.books.add(new Book("Book " + i, isbn, "Author", 2020, 1));
            lib.borrow("Prof", isbn);
        }

        assert lib.findMember("Prof").borrowed.size() == 6 : "Expected 6 borrowed books, but got " + lib.findMember("Prof").borrowed.size();
        assert lib.loans.get(0).dueDate.dayNumber() == 30 : "Expected dueDay 30, but got " + lib.loans.get(0).dueDate.dayNumber();
    }

    /**
     * Verifies that non-student/non-staff members follow the guest rule: 7-day period and max 2 loans.
     */
    static void testGuestBorrowLimitAndPeriod() {
        Library lib = new Library();
        lib.books.add(new Book("B1", "1", "A", 2020, 1));
        lib.books.add(new Book("B2", "2", "A", 2020, 1));
        lib.books.add(new Book("B3", "3", "A", 2020, 1));
        lib.members.add(new Member("Guest", "guest", "g@mail.com"));

        lib.borrow("Guest", "1");
        lib.borrow("Guest", "2");
        lib.borrow("Guest", "3");

        assert lib.findMember("Guest").borrowed.size() == 2 : "Expected limit 2, but got " + lib.findMember("Guest").borrowed.size();
        assert lib.findBook("3").available == 1 : "Expected B3 still available, but got " + lib.findBook("3").available;
        assert lib.loans.get(0).dueDate.dayNumber() == 7 : "Expected dueDay 7, but got " + lib.loans.get(0).dueDate.dayNumber();
    }

    /**
     * Verifies that unavailable books and unknown ISBNs cannot be borrowed.
     */
    static void testBorrowUnavailableOrUnknownBook() {
        Library lib = new Library();
        lib.books.add(new Book("Rare", "999", "Author", 2010, 1));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));
        lib.members.add(new Member("Bob", "student", "bob@mail.com"));

        lib.borrow("Ana", "999");
        lib.borrow("Bob", "999");
        lib.borrow("Bob", "UNKNOWN");

        assert lib.findBook("999").available == 0 : "Expected 0 available, but got " + lib.findBook("999").available;
        assert lib.findMember("Bob").borrowed.isEmpty() : "Expected Bob to hold 0 books, but got " + lib.findMember("Bob").borrowed.size();
        assert lib.loans.size() == 1 : "Expected only 1 loan created, but got " + lib.loans.size();
    }

    /**
     * Verifies that returning early or exactly on the due day charges zero fine and restores stock.
     */
    static void testReturnOnTimeAndEarlyHasZeroFine() {
        Library lib = new Library();
        lib.books.add(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.books.add(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));

        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");

        lib.advanceToDay(10);
        double earlyFine = lib.returnBook("Ana", "111");
        lib.advanceToDay(14);
        double exactFine = lib.returnBook("Ana", "222");

        assert earlyFine == 0.0 : "Expected 0.0 early fine, but got " + earlyFine;
        assert exactFine == 0.0 : "Expected 0.0 on-time fine, but got " + exactFine;
        assert lib.findBook("111").available == 1 : "Expected copy restored, but got " + lib.findBook("111").available;
        assert lib.findMember("Ana").borrowed.isEmpty() : "Expected no borrowed books, but got " + lib.findMember("Ana").borrowed.size();
        assert lib.findMember("Ana").finesPaid == 0 : "Expected 0 finesPaid, but got " + lib.findMember("Ana").finesPaid;
    }

    /**
     * Verifies late fine rates for student (1000/day), staff (500/day), and guest (2000/day).
     */
    static void testReturnLateStudentStaffAndGuestFines() {
        Library lib = new Library();
        lib.books.add(new Book("B1", "1", "A", 2020, 3));
        lib.members.add(new Member("Stu", "student", "s@mail.com"));
        lib.members.add(new Member("Stf", "staff", "t@mail.com"));
        lib.members.add(new Member("Gst", "guest", "g@mail.com"));

        lib.borrow("Stu", "1"); // due day 14
        lib.borrow("Stf", "1"); // due day 30
        lib.borrow("Gst", "1"); // due day 7

        lib.advanceToDay(34); // Stu 20 late, Stf 4 late, Gst 27 late
        double stuFine = lib.returnBook("Stu", "1");
        double stfFine = lib.returnBook("Stf", "1");
        double gstFine = lib.returnBook("Gst", "1");

        assert stuFine == 20000.0 : "Expected 20000.0 student fine, but got " + stuFine;
        assert stfFine == 2000.0 : "Expected 2000.0 staff fine, but got " + stfFine;
        assert gstFine == 54000.0 : "Expected 54000.0 guest fine, but got " + gstFine;
        assert lib.findMember("Stu").finesPaid == 20000 : "Expected finesPaid 20000, but got " + lib.findMember("Stu").finesPaid;
        assert lib.findMember("Stf").finesPaid == 2000 : "Expected finesPaid 2000, but got " + lib.findMember("Stf").finesPaid;
        assert lib.findMember("Gst").finesPaid == 54000 : "Expected finesPaid 54000, but got " + lib.findMember("Gst").finesPaid;
    }

    /**
     * Verifies that returning a book with no matching active loan returns 0 without mutating stock.
     */
    static void testReturnWithNoActiveLoanReturnsZero() {
        Library lib = new Library();
        lib.books.add(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));

        double fineNoLoan = lib.returnBook("Ana", "111");
        assert fineNoLoan == 0.0 : "Expected 0.0, but got " + fineNoLoan;

        lib.borrow("Ana", "111");
        lib.returnBook("Ana", "111");
        double fineDuplicateReturn = lib.returnBook("Ana", "111");
        assert fineDuplicateReturn == 0.0 : "Expected 0.0 on second return, but got " + fineDuplicateReturn;
        assert lib.findBook("111").available == 1 : "Expected available 1, but got " + lib.findBook("111").available;
    }

    /**
     * Verifies fine estimates match per-member-type daily rates across all types.
     */
    static void testEstimateFineByMemberType() {
        Library lib = new Library();
        assert lib.estimateFine("student", 3) == 3000.0 : "Expected 3000.0, but got " + lib.estimateFine("student", 3);
        assert lib.estimateFine("staff", 5) == 2500.0 : "Expected 2500.0, but got " + lib.estimateFine("staff", 5);
        assert lib.estimateFine("guest", 2) == 4000.0 : "Expected 4000.0, but got " + lib.estimateFine("guest", 2);
        assert lib.estimateFine("student", 0) == 0.0 : "Expected 0.0, but got " + lib.estimateFine("student", 0);
    }

    /**
     * Pins the exact legacy main() workflow end-to-end so refactoring cannot alter observable results.
     */
    static void testLegacyMainScenarioEndToEnd() {
        Library lib = new Library();
        lib.books.add(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.books.add(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.members.add(new Member("Ana", "student", "ana@mail.com"));

        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");
        lib.advanceToDay(20);
        double fine = lib.returnBook("Ana", "111");

        assert fine == 6000.0 : "Expected 6000.0, but got " + fine;
        assert lib.findMember("Ana").borrowed.size() == 1 : "Expected 1 held book, but got " + lib.findMember("Ana").borrowed.size();
        assert lib.findMember("Ana").finesPaid == 6000 : "Expected 6000 finesPaid, but got " + lib.findMember("Ana").finesPaid;
        assert lib.findBook("111").available == 2 : "Expected 2 copies of 111, but got " + lib.findBook("111").available;
        assert lib.findBook("222").available == 0 : "Expected 0 copies of 222, but got " + lib.findBook("222").available;
    }

    /**
     * Runs all pure-Java assert tests. Requires JVM assertions enabled via {@code java -ea Library --test}
     * so failed assertions halt execution rather than silently passing.
     */
    static void runAllTests() {
        boolean assertionsEnabled = false;
        assert assertionsEnabled = true;
        if (!assertionsEnabled) {
            throw new IllegalStateException("Assertions are disabled. Run with: java -ea Library --test");
        }
        int passed = 0;
        testStudentBorrowWithinLimit(); passed++;
        testStaffBorrowWithinLimit(); passed++;
        testGuestBorrowLimitAndPeriod(); passed++;
        testBorrowUnavailableOrUnknownBook(); passed++;
        testReturnOnTimeAndEarlyHasZeroFine(); passed++;
        testReturnLateStudentStaffAndGuestFines(); passed++;
        testReturnWithNoActiveLoanReturnsZero(); passed++;
        testEstimateFineByMemberType(); passed++;
        testLegacyMainScenarioEndToEnd(); passed++;
        System.out.println("ALL " + passed + " TESTS PASSED!");
    }
}
