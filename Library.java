import java.util.*;

interface MemberPolicy {

    int borrowLimit();

    int loanPeriodDays();

    double dailyFineRate();

    int maxRenewals();

    Map<String, MemberPolicy> REGISTRY = Map.of(
        "student", new StudentPolicy(),
        "staff", new StaffPolicy()
    );

    MemberPolicy DEFAULT_POLICY = new GuestPolicy();

    static MemberPolicy forType(String memberType) {
        return memberType == null ? DEFAULT_POLICY : REGISTRY.getOrDefault(memberType, DEFAULT_POLICY);
    }
}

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

class Book {
    private final String title;
    private final String isbn;
    private final String author;
    private final int year;
    private final int copies;
    private int available;

    Book(String title, String isbn, String author, int year, int copies) {
        this.title = title;
        this.isbn = isbn;
        this.author = author;
        this.year = year;
        this.copies = copies;
        this.available = copies;
    }

    String getTitle() { return title; }

    String getIsbn() { return isbn; }

    String getAuthor() { return author; }

    int getYear() { return year; }

    int getCopies() { return copies; }

    int getAvailable() { return available; }

    boolean matchesIsbn(String candidateIsbn) {
        return isbn.equals(candidateIsbn);
    }

    boolean isAvailable() {
        return available > 0;
    }

    void checkoutCopy() {
        available--;
    }

    void returnCopy() {
        available++;
    }
}

class Member {
    private final String name;
    private final String type;
    private final MemberPolicy policy;
    private final String email;
    private int finesPaid;
    private final List<String> borrowed = new ArrayList<>();

    Member(String name, String type, String email) {
        this.name = name;
        this.type = type;
        this.policy = MemberPolicy.forType(type);
        this.email = email;
    }

    String getName() { return name; }

    String getType() { return type; }

    MemberPolicy getPolicy() { return policy; }

    String getEmail() { return email; }

    int getFinesPaid() { return finesPaid; }

    int borrowedCount() { return borrowed.size(); }

    boolean matchesName(String candidateName) {
        return name.equals(candidateName);
    }

    boolean hasReachedLimit(int limit) {
        return borrowed.size() >= limit;
    }

    void recordBorrow(String isbn) {
        borrowed.add(isbn);
    }

    void recordReturn(String isbn) {
        borrowed.remove(isbn);
    }

    void recordFine(double fine) {
        finesPaid += (int) fine;
    }
}

final class LibraryDay {
    private final int dayNumber;

    LibraryDay(int dayNumber) {
        this.dayNumber = dayNumber;
    }

    int dayNumber() {
        return dayNumber;
    }

    LibraryDay plusDays(int days) {
        return new LibraryDay(dayNumber + days);
    }

    int daysLateAfter(LibraryDay dueDate) {
        return Math.max(0, dayNumber - dueDate.dayNumber);
    }

    boolean isAfter(LibraryDay other) {
        return dayNumber > other.dayNumber;
    }
}

class Loan {
    private final String isbn;
    private final String memberName;
    private LibraryDay dueDate;
    private boolean returned;
    private int renewalCount;

    Loan(String isbn, String memberName, LibraryDay dueDate) {
        this.isbn = isbn;
        this.memberName = memberName;
        this.dueDate = dueDate;
    }

    LibraryDay getDueDate() { return dueDate; }

    int getRenewalCount() { return renewalCount; }

    boolean isActiveFor(String candidateMember, String candidateIsbn) {
        return !returned && isbn.equals(candidateIsbn) && memberName.equals(candidateMember);
    }

    void markReturned() {
        this.returned = true;
    }

    boolean isOverdueOn(LibraryDay currentDay) {
        return currentDay.isAfter(dueDate);
    }

    void renewBy(int extraDays) {
        this.dueDate = this.dueDate.plusDays(extraDays);
        this.renewalCount++;
    }

    int daysLateOn(LibraryDay returnDay) {
        return returnDay.daysLateAfter(dueDate);
    }
}

final class LoanPolicy {

    boolean canBorrow(Member member) {
        return !member.hasReachedLimit(member.getPolicy().borrowLimit());
    }

    int borrowLimitFor(Member member) {
        return member.getPolicy().borrowLimit();
    }

    LibraryDay calculateDueDate(Member member, LibraryDay checkoutDay) {
        return checkoutDay.plusDays(member.getPolicy().loanPeriodDays());
    }

    String checkRenewalRejection(Member member, Loan loan, LibraryDay currentDay, String isbn) {
        if (loan.isOverdueOn(currentDay)) {
            return "Cannot renew overdue loan: " + isbn;
        }
        if (!hasRemainingRenewals(member, loan)) {
            return member.getName() + " hit renewal limit " + maxRenewalsFor(member);
        }
        return null;
    }

    boolean hasRemainingRenewals(Member member, Loan loan) {
        return loan.getRenewalCount() < member.getPolicy().maxRenewals();
    }

    int maxRenewalsFor(Member member) {
        return member.getPolicy().maxRenewals();
    }

    int renewalPeriodFor(Member member) {
        return member.getPolicy().loanPeriodDays();
    }
}

final class FinePolicy {

    double calculateFine(Member member, int daysLate) {
        return member.getPolicy().dailyFineRate() * daysLate;
    }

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

    public Library() {
        this(new LoanPolicy(), new FinePolicy());
    }

    Library(LoanPolicy loanPolicy, FinePolicy finePolicy) {
        this.loanPolicy = loanPolicy;
        this.finePolicy = finePolicy;
    }

    void addBook(Book book) { books.add(book); }

    void registerMember(Member member) { members.add(member); }

    List<Loan> getLoans() { return Collections.unmodifiableList(loans); }

    void advanceToDay(int dayNumber) {
        this.currentDay = new LibraryDay(dayNumber);
    }

    Book findBook(String isbn) {
        for (Book b : books) if (b.matchesIsbn(isbn)) return b;
        return null;
    }

    Member findMember(String name) {
        for (Member m : members) if (m.matchesName(name)) return m;
        return null;
    }

    Loan findActiveLoan(String memberName, String isbn) {
        Loan matched = null;
        for (Loan loan : loans) {
            if (loan.isActiveFor(memberName, isbn)) {
                matched = loan;
            }
        }
        return matched;
    }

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

    double estimateFine(String memberType, int daysLate) {
        return finePolicy.estimateFine(memberType, daysLate);
    }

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
        demo.renewBook("Ana", "333");
        demo.renewBook("Ana", "333");
        demo.renewBook("Ana", "333");
        demo.advanceToDay(5);
        demo.renewBook("Guest", "333");
    }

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

    static void testReturnLateStudentStaffAndGuestFines() {
        Library lib = new Library();
        lib.addBook(new Book("B1", "1", "A", 2020, 3));
        lib.registerMember(new Member("Stu", "student", "s@mail.com"));
        lib.registerMember(new Member("Stf", "staff", "t@mail.com"));
        lib.registerMember(new Member("Gst", "guest", "g@mail.com"));

        lib.borrow("Stu", "1");
        lib.borrow("Stf", "1");
        lib.borrow("Gst", "1");

        lib.advanceToDay(34);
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

    static void testEstimateFineByMemberType() {
        Library lib = new Library();
        assert lib.estimateFine("student", 3) == 3000.0 : "Expected 3000.0, but got " + lib.estimateFine("student", 3);
        assert lib.estimateFine("staff", 5) == 2500.0 : "Expected 2500.0, but got " + lib.estimateFine("staff", 5);
        assert lib.estimateFine("guest", 2) == 4000.0 : "Expected 4000.0, but got " + lib.estimateFine("guest", 2);
        assert lib.estimateFine("student", 0) == 0.0 : "Expected 0.0, but got " + lib.estimateFine("student", 0);
    }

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

    static void testStudentRenewalExtendsDueDateUpToLimit() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111");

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

    static void testStaffRenewalAllowsUpToThreeRenewals() {
        Library lib = new Library();
        lib.addBook(new Book("Design Patterns", "333", "GoF", 1994, 1));
        lib.registerMember(new Member("Prof", "staff", "prof@mail.com"));
        lib.borrow("Prof", "333");

        assert lib.renewBook("Prof", "333") : "Expected staff renewal 1 to succeed";
        assert lib.renewBook("Prof", "333") : "Expected staff renewal 2 to succeed";
        assert lib.renewBook("Prof", "333") : "Expected staff renewal 3 to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 120 : "Expected dueDay 120, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
        assert !lib.renewBook("Prof", "333") : "Expected staff renewal 4 to be rejected";
    }

    static void testGuestCannotRenewLoan() {
        Library lib = new Library();
        lib.addBook(new Book("Clean Code", "222", "Martin", 2008, 1));
        lib.registerMember(new Member("Visitor", "guest", "v@mail.com"));
        lib.borrow("Visitor", "222");

        lib.advanceToDay(3);
        boolean renewed = lib.renewBook("Visitor", "222");
        assert !renewed : "Expected guest renewal to be rejected";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 7 : "Expected dueDay to stay 7, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

    static void testOverdueLoanCannotBeRenewed() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111");

        lib.advanceToDay(15);
        boolean renewed = lib.renewBook("Ana", "111");
        assert !renewed : "Expected overdue loan renewal to be rejected";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 14 : "Expected dueDay to stay 14, but got " + lib.getLoans().get(0).getDueDate().dayNumber();
    }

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

    static void testRenewOnExactDueDayAvoidsLateFine() {
        Library lib = new Library();
        lib.addBook(new Book("Refactoring", "111", "Fowler", 2018, 1));
        lib.registerMember(new Member("Ana", "student", "ana@mail.com"));
        lib.borrow("Ana", "111");

        lib.advanceToDay(14);
        assert lib.renewBook("Ana", "111") : "Expected renewal on exact due day to succeed";
        assert lib.getLoans().get(0).getDueDate().dayNumber() == 28 : "Expected dueDay 28, but got " + lib.getLoans().get(0).getDueDate().dayNumber();

        lib.advanceToDay(20);
        double fine = lib.returnBook("Ana", "111");
        assert fine == 0.0 : "Expected 0.0 fine after renewal, but got " + fine;
    }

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
