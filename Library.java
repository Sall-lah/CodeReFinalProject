// Library - refactored loan + fine system (single-file pure Java).
// Compile & demo: javac Library.java && java Library
// Run TDD tests:  javac Library.java && java -ea Library --test
import java.util.*;

/**
 * Polymorphic strategy defining lending and fine rules per member category.
 * Replaces repeated {@code if ("student") / else if ("staff") / else} chains
 * so adding a new member category requires adding one implementation instead
 * of editing multiple methods in {@link Library}.
 */
interface MemberPolicy {
    /** Maximum number of books a member under this policy may hold concurrently. */
    int borrowLimit();

    /** Standard number of days before a newly borrowed book becomes due. */
    int loanPeriodDays();

    /** Daily overdue fine rate charged per late day. */
    double dailyFineRate();

    /** Maximum number of renewals allowed per loan under this policy. */
    int maxRenewals();

    /** Registry mapping member type codes to polymorphic policies with guest fallback. */
    Map<String, MemberPolicy> REGISTRY = Map.of(
        "student", new StudentPolicy(),
        "staff", new StaffPolicy()
    );

    /** Fallback policy applied to guests and unrecognized member types. */
    MemberPolicy DEFAULT_POLICY = new GuestPolicy();

    /**
     * Resolves a member type string to its corresponding {@link MemberPolicy}
     * without branching conditionals.
     */
    static MemberPolicy forType(String memberType) {
        return memberType == null ? DEFAULT_POLICY : REGISTRY.getOrDefault(memberType, DEFAULT_POLICY);
    }
}

/**
 * Lending and fine rules for student members.
 */
final class StudentPolicy implements MemberPolicy {
    private static final int BORROW_LIMIT = 5;
    private static final int LOAN_PERIOD_DAYS = 14;
    private static final double DAILY_FINE_RATE = 1000.0;
    private static final int MAX_RENEWALS = 2;

    @Override public int borrowLimit() { return BORROW_LIMIT; }
    @Override public int loanPeriodDays() { return LOAN_PERIOD_DAYS; }
    @Override public double dailyFineRate() { return DAILY_FINE_RATE; }
    @Override public int maxRenewals() { return MAX_RENEWALS; }
}

/**
 * Lending and fine rules for staff members.
 */
final class StaffPolicy implements MemberPolicy {
    private static final int BORROW_LIMIT = 20;
    private static final int LOAN_PERIOD_DAYS = 30;
    private static final double DAILY_FINE_RATE = 500.0;
    private static final int MAX_RENEWALS = 3;

    @Override public int borrowLimit() { return BORROW_LIMIT; }
    @Override public int loanPeriodDays() { return LOAN_PERIOD_DAYS; }
    @Override public double dailyFineRate() { return DAILY_FINE_RATE; }
    @Override public int maxRenewals() { return MAX_RENEWALS; }
}

/**
 * Lending and fine rules for guest and default members.
 */
final class GuestPolicy implements MemberPolicy {
    private static final int BORROW_LIMIT = 2;
    private static final int LOAN_PERIOD_DAYS = 7;
    private static final double DAILY_FINE_RATE = 2000.0;
    private static final int MAX_RENEWALS = 0;

    @Override public int borrowLimit() { return BORROW_LIMIT; }
    @Override public int loanPeriodDays() { return LOAN_PERIOD_DAYS; }
    @Override public double dailyFineRate() { return DAILY_FINE_RATE; }
    @Override public int maxRenewals() { return MAX_RENEWALS; }
}

/**
 * Represents a catalog book and protects its copy-availability invariant so
 * callers cannot directly corrupt inventory counts.
 */
class Book {
    private final String title;
    private final String isbn;
    private final String author;
    private final int year;
    private final int copies;
    private int available;

    /**
     * Creates a book with all copies initially available on the shelf.
     */
    Book(String title, String isbn, String author, int year, int copies) {
        this.title = title;
        this.isbn = isbn;
        this.author = author;
        this.year = year;
        this.copies = copies;
        this.available = copies;
    }

    /** Returns the book title for user-facing messages and reports. */
    String getTitle() { return title; }

    /** Returns the ISBN identifier. */
    String getIsbn() { return isbn; }

    /** Returns the book author. */
    String getAuthor() { return author; }

    /** Returns the publication year. */
    int getYear() { return year; }

    /** Returns total owned copies. */
    int getCopies() { return copies; }

    /** Returns the number of copies currently on the shelf. */
    int getAvailable() { return available; }

    /** Returns true when this book matches the given ISBN. */
    boolean matchesIsbn(String candidateIsbn) {
        return isbn.equals(candidateIsbn);
    }

    /** Returns true when at least one copy can be checked out. */
    boolean isAvailable() {
        return available > 0;
    }

    /** Decrements available stock when a copy is loaned out. */
    void checkoutCopy() {
        available--;
    }

    /** Restores available stock when a copy is returned. */
    void returnCopy() {
        available++;
    }
}

/**
 * Represents a library member and encapsulates borrowed ISBNs and accumulated fines
 * so {@link Library} does not reach directly into member internals.
 */
class Member {
    private final String name;
    private final String type;
    private final MemberPolicy policy;
    private final String email;
    private int finesPaid;
    private final List<String> borrowed = new ArrayList<>();

    /**
     * Creates a library member and binds its polymorphic {@link MemberPolicy} once
     * so downstream operations never branch on raw type strings.
     */
    Member(String name, String type, String email) {
        this.name = name;
        this.type = type;
        this.policy = MemberPolicy.forType(type);
        this.email = email;
    }

    /** Returns the member's unique display name. */
    String getName() { return name; }

    /** Returns the raw member type string. */
    String getType() { return type; }

    /** Returns the polymorphic lending and fine policy for this member. */
    MemberPolicy getPolicy() { return policy; }

    /** Returns the member's email address. */
    String getEmail() { return email; }

    /** Returns total fines paid so far. */
    int getFinesPaid() { return finesPaid; }

    /** Returns the count of books currently held by this member. */
    int borrowedCount() { return borrowed.size(); }

    /** Returns true when this member matches the given name. */
    boolean matchesName(String candidateName) {
        return name.equals(candidateName);
    }

    /** Returns true when the member has already reached or exceeded {@code limit}. */
    boolean hasReachedLimit(int limit) {
        return borrowed.size() >= limit;
    }

    /** Records a newly borrowed ISBN on this member's account. */
    void recordBorrow(String isbn) {
        borrowed.add(isbn);
    }

    /** Removes a returned ISBN from this member's active borrows. */
    void recordReturn(String isbn) {
        borrowed.remove(isbn);
    }

    /** Accumulates a paid fine onto the member's running total. */
    void recordFine(double fine) {
        finesPaid += (int) fine;
    }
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

/**
 * Represents a single checkout record and owns its return state and overdue computation
 * rather than exposing mutable fields to {@link Library}.
 */
class Loan {
    private final String isbn;
    private final String memberName;
    private LibraryDay dueDate;
    private boolean returned;
    private int renewalCount;

    /**
     * Opens an active loan for {@code memberName} on {@code isbn} due on {@code dueDate}.
     */
    Loan(String isbn, String memberName, LibraryDay dueDate) {
        this.isbn = isbn;
        this.memberName = memberName;
        this.dueDate = dueDate;
    }

    /** Returns the due date for this loan. */
    LibraryDay getDueDate() { return dueDate; }

    /** Returns the number of times this loan has been renewed. */
    int getRenewalCount() { return renewalCount; }

    /** Returns true when this loan is still active for the given member and ISBN. */
    boolean isActiveFor(String candidateMember, String candidateIsbn) {
        return !returned && isbn.equals(candidateIsbn) && memberName.equals(candidateMember);
    }

    /** Marks the loan as closed once the book is returned. */
    void markReturned() {
        this.returned = true;
    }

    /** Returns true when {@code currentDay} is strictly past the loan's due date. */
    boolean isOverdueOn(LibraryDay currentDay) {
        return currentDay.isAfter(dueDate);
    }

    /**
     * Extends this loan's due date by {@code extraDays} and increments the renewal counter.
     */
    void renewBy(int extraDays) {
        this.dueDate = this.dueDate.plusDays(extraDays);
        this.renewalCount++;
    }

    /** Computes how many days late this loan is on {@code returnDay}. */
    int daysLateOn(LibraryDay returnDay) {
        return returnDay.daysLateAfter(dueDate);
    }
}

/**
 * Encapsulates lending eligibility and due-date calculation rules extracted from
 * {@link Library} so borrowing policies evolve independently of catalog management.
 */
final class LoanPolicy {
    /**
     * Returns true when the member still has capacity under their polymorphic borrow limit.
     */
    boolean canBorrow(Member member) {
        return !member.hasReachedLimit(member.getPolicy().borrowLimit());
    }

    /**
     * Returns the maximum concurrent borrow limit governing {@code member}.
     */
    int borrowLimitFor(Member member) {
        return member.getPolicy().borrowLimit();
    }

    /**
     * Computes the initial due date for a checkout occurring on {@code checkoutDay}.
     */
    LibraryDay calculateDueDate(Member member, LibraryDay checkoutDay) {
        return checkoutDay.plusDays(member.getPolicy().loanPeriodDays());
    }

    /**
     * Evaluates all renewal policy rules (overdue status and per-member-type limit)
     * in one place so {@link Library#renewBook(String, String)} remains a thin orchestrator.
     *
     * @return a human-readable rejection reason, or {@code null} when renewal is permitted
     */
    String checkRenewalRejection(Member member, Loan loan, LibraryDay currentDay, String isbn) {
        if (loan.isOverdueOn(currentDay)) {
            return "Cannot renew overdue loan: " + isbn;
        }
        if (!hasRemainingRenewals(member, loan)) {
            return member.getName() + " hit renewal limit " + maxRenewalsFor(member);
        }
        return null;
    }

    /**
     * Returns true when {@code member} has remaining renewals under their policy.
     */
    boolean hasRemainingRenewals(Member member, Loan loan) {
        return loan.getRenewalCount() < member.getPolicy().maxRenewals();
    }

    /**
     * Returns the maximum allowed renewals for {@code member}.
     */
    int maxRenewalsFor(Member member) {
        return member.getPolicy().maxRenewals();
    }

    /**
     * Returns the number of days added when {@code member} renews an active loan.
     */
    int renewalPeriodFor(Member member) {
        return member.getPolicy().loanPeriodDays();
    }
}

/**
 * Encapsulates overdue fine calculation extracted from {@link Library} so both
 * returns and quotes share a single fine computation authority.
 */
final class FinePolicy {
    /**
     * Computes the overdue fine for {@code member} given {@code daysLate}.
     */
    double calculateFine(Member member, int daysLate) {
        return member.getPolicy().dailyFineRate() * daysLate;
    }

    /**
     * Estimates an overdue fine from a raw member type code and late-day count.
     */
    double estimateFine(String memberType, int daysLate) {
        return MemberPolicy.forType(memberType).dailyFineRate() * daysLate;
    }
}

public class Library {
    private final List<Book> books = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();
    private final List<Loan> loans = new ArrayList<>();
    private final LoanPolicy loanPolicy;
    private final FinePolicy finePolicy;
    private LibraryDay currentDay = new LibraryDay(0);

    /**
     * Creates a library configured with default {@link LoanPolicy} and {@link FinePolicy}.
     */
    public Library() {
        this(new LoanPolicy(), new FinePolicy());
    }

    /**
     * Creates a library with injected policies to support substitution and isolated testing.
     */
    Library(LoanPolicy loanPolicy, FinePolicy finePolicy) {
        this.loanPolicy = loanPolicy;
        this.finePolicy = finePolicy;
    }

    /** Adds a book to the library catalog. */
    void addBook(Book book) { books.add(book); }

    /** Registers a member with the library. */
    void registerMember(Member member) { members.add(member); }

    /** Returns an unmodifiable view of recorded loans for inspection and testing. */
    List<Loan> getLoans() { return Collections.unmodifiableList(loans); }

    /**
     * Advances the library clock to the given day number.
     */
    void advanceToDay(int dayNumber) {
        this.currentDay = new LibraryDay(dayNumber);
    }

    /** Finds a catalog book by ISBN, or returns null if absent. */
    Book findBook(String isbn) {
        for (Book b : books) if (b.matchesIsbn(isbn)) return b;
        return null;
    }

    /** Finds a registered member by name, or returns null if absent. */
    Member findMember(String name) {
        for (Member m : members) if (m.matchesName(name)) return m;
        return null;
    }

    /**
     * Finds the latest active loan matching {@code memberName} and {@code isbn}.
     * Extracted from {@link #returnBook(String, String)} to reduce nesting and reuse in future workflows.
     */
    Loan findActiveLoan(String memberName, String isbn) {
        Loan matched = null;
        for (Loan loan : loans) {
            if (loan.isActiveFor(memberName, isbn)) {
                matched = loan;
            }
        }
        return matched;
    }

    /**
     * Checks out a book to a member when permitted by {@link LoanPolicy} and stock is available.
     */
    void borrow(String memberName, String isbn) {
        Member m = findMember(memberName);
        if (!loanPolicy.canBorrow(m)) {
            System.out.println(m.getName() + " hit limit " + loanPolicy.borrowLimitFor(m));
            return;
        }
        Book b = findBook(isbn);
        if (b == null || !b.isAvailable()) { System.out.println("Unavailable: " + isbn); return; }
        b.checkoutCopy();
        m.recordBorrow(isbn);
        LibraryDay dueDate = loanPolicy.calculateDueDate(m, currentDay);
        loans.add(new Loan(isbn, m.getName(), dueDate));
        System.out.println(m.getName() + " borrowed " + b.getTitle() + ", due day " + dueDate.dayNumber());
    }

    /**
     * Processes a book return, restores inventory, and delegates fine computation to {@link FinePolicy}.
     */
    double returnBook(String memberName, String isbn) {
        Member m = findMember(memberName);
        Loan loan = findActiveLoan(memberName, isbn);
        if (loan == null) { System.out.println("No loan"); return 0; }
        loan.markReturned();
        Book b = findBook(isbn);
        b.returnCopy();
        m.recordReturn(isbn);
        int daysLate = loan.daysLateOn(currentDay);
        double fine = finePolicy.calculateFine(m, daysLate);
        m.recordFine(fine);
        System.out.println(m.getName() + " returned " + b.getTitle() + ", " + daysLate + " late, fine " + fine);
        return fine;
    }

    /**
     * Estimates the overdue fine for a given member type and number of late days via {@link FinePolicy}.
     */
    double estimateFine(String memberType, int daysLate) {
        return finePolicy.estimateFine(memberType, daysLate);
    }

    /**
     * Renews an active, non-overdue loan when permitted by {@link LoanPolicy}.
     *
     * @return true if the renewal succeeded, false if rejected by policy or missing loan
     */
    boolean renewBook(String memberName, String isbn) {
        Member m = findMember(memberName);
        Loan loan = findActiveLoan(memberName, isbn);
        if (m == null || loan == null) {
            System.out.println("No active loan to renew: " + isbn);
            return false;
        }
        String rejection = loanPolicy.checkRenewalRejection(m, loan, currentDay, isbn);
        if (rejection != null) {
            System.out.println(rejection);
            return false;
        }
        loan.renewBy(loanPolicy.renewalPeriodFor(m));
        System.out.println(m.getName() + " renewed " + isbn + ", new due day " + loan.getDueDate().dayNumber()
                + " (renewal " + loan.getRenewalCount() + "/" + loanPolicy.maxRenewalsFor(m) + ")");
        return true;
    }

    /**
     * Prints a summary report of each member's current holdings and accumulated fines.
     */
    void report() {
        System.out.println("-- report day " + currentDay.dayNumber() + " --");
        for (Member m : members) {
            System.out.println(m.getName() + " holds " + m.borrowedCount() + ", fines " + m.getFinesPaid());
        }
    }

    public static void main(String[] a) {
        if (a.length > 0 && "--test".equals(a[0])) {
            runAllTests();
            return;
        }
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.addBook(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");
        lib.advanceToDay(20);
        lib.returnBook("Ana", "111");
        lib.report();
        System.out.println("Estimate staff 5 late: " + lib.estimateFine("staff", 5));

        System.out.println("\n-- New Feature Demo: Renewals with a Limit --");
        Library demo = new Library();
        demo.addBook(new Book("Design Patterns", "333", "GoF", 1994, 2));
        demo.registerMember(new Member("Ana", "student", "ana@mail.com"));
        demo.registerMember(new Member("Guest", "guest", "guest@mail.com"));
        demo.borrow("Ana", "333");
        demo.borrow("Guest", "333");
        demo.advanceToDay(10);
        demo.renewBook("Ana", "333");   // allowed (1/2), extends due day to 28
        demo.renewBook("Ana", "333");   // allowed (2/2), extends due day to 42
        demo.renewBook("Ana", "333");   // rejected: hit limit 2
        demo.advanceToDay(5);
        demo.renewBook("Guest", "333"); // rejected: guest limit 0
    }

    // ==================== CHARACTERIZATION TEST SUITE (Pure Java assert) ====================

    /**
     * Verifies that a student borrow applies the 14-day period, decrements available copies,
     * and records both the member's borrowed ISBN and the active loan.
     */
    static void testStudentBorrowWithinLimit() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.advanceToDay(5);

        lib.borrow("Ana", "111");

        assert lib.findBook("111").getAvailable() == 1 : "Expected 1 copy left, but got " + lib.findBook("111").getAvailable();
        assert lib.findMember("Ana").borrowedCount() == 1 : "Expected 1 borrowed book, but got " + lib.findMember("Ana").borrowedCount();
        assert lib.getLoans().size() == 1 : "Expected 1 loan, but got " + lib.getLoans().size();
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 19 : "Expected dueDay 19, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies that staff members receive a 30-day loan period and can exceed the student limit of 5.
     */
    static void testStaffBorrowWithinLimit() {
        Library lib = new Library();
        lib.registerMember(new Member("Prof", "staff", "prof@mail.com"));
        for (int i = 1; i <= 6; i++) {
            String isbn = "ISBN-" + i;
            lib.addBook(new Book("Book " + i, isbn, "Author", 2020, 1));
            lib.borrow("Prof", isbn);
        }

        assert lib.findMember("Prof").borrowedCount() == 6 : "Expected 6 borrowed books, but got " + lib.findMember("Prof").borrowedCount();
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 30 : "Expected dueDay 30, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies that non-student/non-staff members follow the guest rule: 7-day period and max 2 loans.
     */
    static void testGuestBorrowLimitAndPeriod() {
        Library lib = new Library();
        lib.addBook(new Book("B1", "1", "A", 2020, 1));
        lib.addBook(new Book("B2", "2", "A", 2020, 1));
        lib.addBook(new Book("B3", "3", "A", 2020, 1));
        lib.registerMember(new Member("Guest", "guest", "g@mail.com"));

        lib.borrow("Guest", "1");
        lib.borrow("Guest", "2");
        lib.borrow("Guest", "3");

        assert lib.findMember("Guest").borrowedCount() == 2 : "Expected limit 2, but got " + lib.findMember("Guest").borrowedCount();
        assert lib.findBook("3").getAvailable() == 1 : "Expected B3 still available, but got " + lib.findBook("3").getAvailable();
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 7 : "Expected dueDay 7, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies that unavailable books and unknown ISBNs cannot be borrowed.
     */
    static void testBorrowUnavailableOrUnknownBook() {
        Library lib = new Library();
        lib.addBook(new Book("Rare", "999", "Author", 2010, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.registerMember(new Member("Bob", "student", "bob@mail.com"));

        lib.borrow("Ana", "999");
        lib.borrow("Bob", "999");
        lib.borrow("Bob", "UNKNOWN");

        assert lib.findBook("999").getAvailable() == 0 : "Expected 0 available, but got " + lib.findBook("999").getAvailable();
        assert lib.findMember("Bob").borrowedCount() == 0 : "Expected Bob to hold 0 books, but got " + lib.findMember("Bob").borrowedCount();
        assert lib.getLoans().size() == 1 : "Expected only 1 loan created, but got " + lib.getLoans().size();
    }

    /**
     * Verifies that returning early or exactly on the due day charges zero fine and restores stock.
     */
    static void testReturnOnTimeAndEarlyHasZeroFine() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.addBook(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));

        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");

        lib.advanceToDay(10);
        double earlyFine = lib.returnBook("Ana", "111");
        lib.advanceToDay(14);
        double exactFine = lib.returnBook("Ana", "222");

        assert earlyFine == 0.0 : "Expected 0.0 early fine, but got " + earlyFine;
        assert exactFine == 0.0 : "Expected 0.0 on-time fine, but got " + exactFine;
        assert lib.findBook("111").getAvailable() == 1 : "Expected copy restored, but got " + lib.findBook("111").getAvailable();
        assert lib.findMember("Ana").borrowedCount() == 0 : "Expected no borrowed books, but got " + lib.findMember("Ana").borrowedCount();
        assert lib.findMember("Ana").getFinesPaid() == 0 : "Expected 0 finesPaid, but got " + lib.findMember("Ana").getFinesPaid();
    }

    /**
     * Verifies late fine rates for student (1000/day), staff (500/day), and guest (2000/day).
     */
    static void testReturnLateStudentStaffAndGuestFines() {
        Library lib = new Library();
        lib.addBook(new Book("B1", "1", "A", 2020, 3));
        lib.registerMember(new Member("Stu", "student", "s@mail.com"));
        lib.registerMember(new Member("Stf", "staff", "t@mail.com"));
        lib.registerMember(new Member("Gst", "guest", "g@mail.com"));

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
        assert lib.findMember("Stu").getFinesPaid() == 20000 : "Expected finesPaid 20000, but got " + lib.findMember("Stu").getFinesPaid();
        assert lib.findMember("Stf").getFinesPaid() == 2000 : "Expected finesPaid 2000, but got " + lib.findMember("Stf").getFinesPaid();
        assert lib.findMember("Gst").getFinesPaid() == 54000 : "Expected finesPaid 54000, but got " + lib.findMember("Gst").getFinesPaid();
    }

    /**
     * Verifies that returning a book with no matching active loan returns 0 without mutating stock.
     */
    static void testReturnWithNoActiveLoanReturnsZero() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));

        double fineNoLoan = lib.returnBook("Ana", "111");
        assert fineNoLoan == 0.0 : "Expected 0.0, but got " + fineNoLoan;

        lib.borrow("Ana", "111");
        lib.returnBook("Ana", "111");
        double fineDuplicateReturn = lib.returnBook("Ana", "111");
        assert fineDuplicateReturn == 0.0 : "Expected 0.0 on second return, but got " + fineDuplicateReturn;
        assert lib.findBook("111").getAvailable() == 1 : "Expected available 1, but got " + lib.findBook("111").getAvailable();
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
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 2));
        lib.addBook(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));

        lib.borrow("Ana", "111");
        lib.borrow("Ana", "222");
        lib.advanceToDay(20);
        double fine = lib.returnBook("Ana", "111");

        assert fine == 6000.0 : "Expected 6000.0, but got " + fine;
        assert lib.findMember("Ana").borrowedCount() == 1 : "Expected 1 held book, but got " + lib.findMember("Ana").borrowedCount();
        assert lib.findMember("Ana").getFinesPaid() == 6000 : "Expected 6000 finesPaid, but got " + lib.findMember("Ana").getFinesPaid();
        assert lib.findBook("111").getAvailable() == 2 : "Expected 2 copies of 111, but got " + lib.findBook("111").getAvailable();
        assert lib.findBook("222").getAvailable() == 0 : "Expected 0 copies of 222, but got " + lib.findBook("222").getAvailable();
    }

    // ==================== NEW FEATURE TDD TESTS: RENEWALS WITH A LIMIT ====================

    /**
     * Verifies a student can renew an active loan up to 2 times (extending by 14 days each time)
     * and that a 3rd renewal attempt is rejected without changing the due date.
     */
    static void testStudentRenewalExtendsDueDateUpToLimit() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111"); // due day 14

        lib.advanceToDay(10);
        boolean first = lib.renewBook("Ana", "111");
        assert first : "Expected 1st student renewal to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 28 : "Expected dueDay 28, but got " + lib.getLoans().get(0).getDueDate().dayNumber();

        lib.advanceToDay(20);
        boolean second = lib.renewBook("Ana", "111");
        assert second : "Expected 2nd student renewal to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 42 : "Expected dueDay 42, but got " + lib.getLoans().get(0).getDueDate().dayNumber();

        boolean third = lib.renewBook("Ana", "111");
        assert !third : "Expected 3rd student renewal to fail after reaching limit 2";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 42 : "Expected dueDay to remain 42, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies staff members can renew up to 3 times (extending by 30 days each) and fail on the 4th.
     */
    static void testStaffRenewalAllowsUpToThreeRenewals() {
        Library lib = new Library();
        lib.addBook(new Book("Design Patterns", "333", "GoF", 1994, 1));
        lib.registerMember(new Member("Prof", "staff", "prof@mail.com"));
        lib.borrow("Prof", "333"); // due day 30

        assert lib.renewBook("Prof", "333") : "Expected staff renewal 1 to succeed";
        assert lib.renewBook("Prof", "333") : "Expected staff renewal 2 to succeed";
        assert lib.renewBook("Prof", "333") : "Expected staff renewal 3 to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 120 : "Expected dueDay 120, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
        assert !lib.renewBook("Prof", "333") : "Expected staff renewal 4 to be rejected";
    }

    /**
     * Verifies guest members have a renewal limit of 0 and cannot renew loans.
     */
    static void testGuestCannotRenewLoan() {
        Library lib = new Library();
        lib.addBook(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.registerMember(new Member("Visitor", "guest", "v@mail.com"));
        lib.borrow("Visitor", "222"); // due day 7

        lib.advanceToDay(3);
        boolean renewed = lib.renewBook("Visitor", "222");
        assert !renewed : "Expected guest renewal to be rejected";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 7 : "Expected dueDay to stay 7, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies overdue loans cannot be renewed even when the member still has unused renewals.
     */
    static void testOverdueLoanCannotBeRenewed() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111"); // due day 14

        lib.advanceToDay(15); // 1 day overdue
        boolean renewed = lib.renewBook("Ana", "111");
        assert !renewed : "Expected overdue loan renewal to be rejected";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 14 : "Expected dueDay to stay 14, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    /**
     * Verifies renewal fails cleanly for unknown members, non-existent loans, and returned loans.
     */
    static void testRenewNonExistentOrReturnedLoanFails() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));

        assert !lib.renewBook("Ghost", "111") : "Expected unknown member renewal to fail";
        assert !lib.renewBook("Ana", "111") : "Expected unborrowed book renewal to fail";

        lib.borrow("Ana", "111");
        lib.returnBook("Ana", "111");
        assert !lib.renewBook("Ana", "111") : "Expected returned loan renewal to fail";
    }

    /**
     * Verifies renewing on the exact due day succeeds and prevents overdue fines on later return.
     */
    static void testRenewOnExactDueDayAvoidsLateFine() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111"); // due day 14

        lib.advanceToDay(14); // exact due day -> not overdue yet
        assert lib.renewBook("Ana", "111") : "Expected renewal on exact due day to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 28 : "Expected dueDay 28, but got " + lib.getLoans().get(0).getDueDate().dayNumber();

        lib.advanceToDay(20);
        double fine = lib.returnBook("Ana", "111");
        assert fine == 0.0 : "Expected 0.0 fine after renewal, but got " + fine;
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
        testStudentRenewalExtendsDueDateUpToLimit(); passed++;
        testStaffRenewalAllowsUpToThreeRenewals(); passed++;
        testGuestCannotRenewLoan(); passed++;
        testOverdueLoanCannotBeRenewed(); passed++;
        testRenewNonExistentOrReturnedLoanFails(); passed++;
        testRenewOnExactDueDayAvoidsLateFine(); passed++;
        System.out.println("ALL " + passed + " TESTS PASSED!");
    }
}
