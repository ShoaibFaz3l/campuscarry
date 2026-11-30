package com.campuscarry.seed;

import com.campuscarry.chat.entity.ChatConversation;
import com.campuscarry.chat.entity.ChatMessage;
import com.campuscarry.chat.entity.MessageType;
import com.campuscarry.chat.repository.ChatConversationRepository;
import com.campuscarry.chat.repository.ChatMessageRepository;
import com.campuscarry.dispute.entity.Dispute;
import com.campuscarry.dispute.entity.DisputeEvidence;
import com.campuscarry.dispute.entity.DisputeReason;
import com.campuscarry.dispute.entity.DisputeStatus;
import com.campuscarry.dispute.repository.DisputeEvidenceRepository;
import com.campuscarry.dispute.repository.DisputeRepository;
import com.campuscarry.handover.entity.HandoverOtp;
import com.campuscarry.handover.entity.OtpStatus;
import com.campuscarry.handover.repository.HandoverOtpRepository;
import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.payment.entity.PaymentTransaction;
import com.campuscarry.payment.repository.PaymentTransactionRepository;
import com.campuscarry.purchase.entity.PurchaseReceipt;
import com.campuscarry.purchase.repository.PurchaseReceiptRepository;
import com.campuscarry.rating.entity.Rating;
import com.campuscarry.rating.repository.RatingRepository;
import com.campuscarry.request.entity.Category;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.repository.CategoryRepository;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.task.entity.TaskStatusHistory;
import com.campuscarry.task.repository.TaskAssignmentRepository;
import com.campuscarry.task.repository.TaskStatusHistoryRepository;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.entity.Role;
import com.campuscarry.user.entity.RoleName;
import com.campuscarry.user.entity.StudentVerification;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.repository.RoleRepository;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Seeds a complete, internally-consistent demo dataset on first boot: one
 * admin, 15 verified students with varied trust scores, and 12 requests
 * spanning every stage of the lifecycle (OPEN, IN_TRANSIT with receipts,
 * COMPLETED with mutual ratings and a verified OTP log, DISPUTED with
 * evidence). Idempotent — checks for the admin account before doing
 * anything, so restarting the app never duplicates data.
 * <p>
 * Disable in any environment that shouldn't auto-seed (e.g. production) by
 * setting {@code app.seed.enabled=false}.
 */
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEMO_PASSWORD = "Student@123";
    private static final String ADMIN_PASSWORD = "Admin@123";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentVerificationRepository verificationRepository;
    private final TrustScoreRepository trustScoreRepository;
    private final CategoryRepository categoryRepository;
    private final RequestRepository requestRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PurchaseReceiptRepository purchaseReceiptRepository;
    private final HandoverOtpRepository handoverOtpRepository;
    private final RatingRepository ratingRepository;
    private final DisputeRepository disputeRepository;
    private final DisputeEvidenceRepository disputeEvidenceRepository;
    private final ChatConversationRepository chatConversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                            RoleRepository roleRepository,
                            StudentVerificationRepository verificationRepository,
                            TrustScoreRepository trustScoreRepository,
                            CategoryRepository categoryRepository,
                            RequestRepository requestRepository,
                            TaskAssignmentRepository taskAssignmentRepository,
                            TaskStatusHistoryRepository taskStatusHistoryRepository,
                            PaymentTransactionRepository paymentTransactionRepository,
                            PurchaseReceiptRepository purchaseReceiptRepository,
                            HandoverOtpRepository handoverOtpRepository,
                            RatingRepository ratingRepository,
                            DisputeRepository disputeRepository,
                            DisputeEvidenceRepository disputeEvidenceRepository,
                            ChatConversationRepository chatConversationRepository,
                            ChatMessageRepository chatMessageRepository,
                            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.verificationRepository = verificationRepository;
        this.trustScoreRepository = trustScoreRepository;
        this.categoryRepository = categoryRepository;
        this.requestRepository = requestRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.purchaseReceiptRepository = purchaseReceiptRepository;
        this.handoverOtpRepository = handoverOtpRepository;
        this.ratingRepository = ratingRepository;
        this.disputeRepository = disputeRepository;
        this.disputeEvidenceRepository = disputeEvidenceRepository;
        this.chatConversationRepository = chatConversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail("admin@campus.edu")) {
            log.info("Seed data already present — skipping DataInitializer.");
            return;
        }

        log.info("Seeding CampusCarry demo data...");

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new IllegalStateException("STUDENT role missing — was V1 role seed applied?"));
        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role missing — was V1 role seed applied?"));

        User admin = createUser("admin@campus.edu", "+919000000001", "Priya Sharma (Admin)",
                "CampusCarry HQ", null, adminRole, ADMIN_PASSWORD);

        List<User> students = createStudents(studentRole, admin);

        Category electronics = category("electronics-accessories");
        Category stationery = category("stationery");
        Category personalCare = category("personal-care");
        Category documents = category("documents-printing");

        // --- 4 OPEN requests ---
        createOpenRequest(students.get(0), electronics, "Scientific Calculator (Casio fx-991EX)",
                "Need a Casio fx-991EX for tomorrow's exam. Any condition is fine as long as it works.",
                new BigDecimal("850.00"), new BigDecimal("50.00"), "Hostel Block C, Room 204");
        createOpenRequest(students.get(1), personalCare, "Lab Coats (Size M, pack of 2)",
                "Two white lab coats, size M, for the chemistry practical this week.",
                new BigDecimal("600.00"), new BigDecimal("40.00"), "Chemistry Dept. Reception");
        createOpenRequest(students.get(2), electronics, "Arduino Uno + Sensor Kit",
                "Arduino Uno R3 with a basic sensor kit (ultrasonic, IR, temperature) for a robotics project.",
                new BigDecimal("1400.00"), new BigDecimal("100.00"), "Engineering Block, Lab 3");
        createOpenRequest(students.get(3), documents, "Introduction to Algorithms (CLRS)",
                "The CLRS textbook, any edition, from the bookstore near City Center.",
                new BigDecimal("950.00"), new BigDecimal("60.00"), "Main Library Entrance");

        // --- 3 IN_TRANSIT with receipts uploaded ---
        createInTransitRequest(students.get(4), students.get(9), electronics, "Bluetooth Headphones (boAt Rockerz)",
                "Any boAt Rockerz model under budget, black or blue.",
                new BigDecimal("1300.00"), new BigDecimal("80.00"), "Main Gate Security Desk",
                new BigDecimal("1250.00"), "TechZone Electronics");
        createInTransitRequest(students.get(5), students.get(10), stationery, "Organic Chemistry Lab Manual",
                "Lab manual for 2nd year organic chemistry, latest edition.",
                new BigDecimal("450.00"), new BigDecimal("35.00"), "Chemistry Dept. Reception",
                new BigDecimal("420.00"), "Campus Book Depot");
        createInTransitRequest(students.get(6), students.get(11), electronics, "USB-C Charging Cable Pack (3x)",
                "Three 1m USB-C cables, any reliable brand.",
                new BigDecimal("500.00"), new BigDecimal("30.00"), "Hostel Block A Lobby",
                new BigDecimal("470.00"), "Mobile World");

        // --- 3 COMPLETED with mutual ratings and OTP logs ---
        createCompletedRequest(students.get(7), students.get(12), stationery, "Whiteboard Markers Set (4 colors)",
                "A set of 4 whiteboard markers for the study room.",
                new BigDecimal("300.00"), new BigDecimal("25.00"), "Student Activity Center",
                new BigDecimal("280.00"), "Campus Stationery Shop", 5, 5,
                "Super quick and item was exactly as described!", "Polite and communicated well throughout.");
        createCompletedRequest(students.get(8), students.get(13), stationery, "A4 Scientific Notebook (200 pages)",
                "One hardbound scientific notebook for lab records.",
                new BigDecimal("250.00"), new BigDecimal("20.00"), "Physics Dept. Reception",
                new BigDecimal("230.00"), "Campus Stationery Shop", 4, 5,
                "Good service, slightly delayed but kept me updated.", "Very understanding, thank you!");
        createCompletedRequest(students.get(0), students.get(14), stationery, "Concepts of Physics (HC Verma) Vol 1",
                "Volume 1 of HC Verma, used copy is fine.",
                new BigDecimal("400.00"), new BigDecimal("30.00"), "Main Library Entrance",
                new BigDecimal("380.00"), "Campus Book Depot", 5, 4,
                "Book was in great condition, thanks!", "No issues at all, smooth handover.");

        // --- 2 DISPUTED with sample evidence files ---
        createDisputedRequest(students.get(1), students.get(9), electronics, "Wireless Mouse (Logitech M235)",
                "A Logitech M235 wireless mouse, black.",
                new BigDecimal("700.00"), new BigDecimal("45.00"), "Hostel Block B Lobby",
                DisputeReason.WRONG_ITEM,
                "I asked for a Logitech M235 but received a completely different, unbranded mouse.");
        createDisputedRequest(students.get(2), students.get(10), electronics, "Graphing Calculator (TI-84 Plus)",
                "TI-84 Plus graphing calculator for the statistics course.",
                new BigDecimal("2200.00"), new BigDecimal("120.00"), "Math Dept. Reception",
                DisputeReason.DAMAGED,
                "The calculator's screen arrived cracked — unusable for the exam I needed it for.");

        log.info("Seed data complete: 1 admin, {} students, 12 requests.", students.size());
    }

    // ------------------------------------------------------------------
    // Users
    // ------------------------------------------------------------------

    private List<User> createStudents(Role studentRole, User admin) {
        String[][] profiles = {
                {"Aarav Mehta", "Computer Science, 3rd Year", "CSE21B001"},
                {"Diya Patel", "Electronics & Comm., 2nd Year", "ECE22B014"},
                {"Kabir Singh", "Mechanical Engg., 4th Year", "MEC20B033"},
                {"Ananya Iyer", "Computer Science, 1st Year", "CSE23B072"},
                {"Vivaan Reddy", "Civil Engineering, 3rd Year", "CIV21B019"},
                {"Ishita Gupta", "Chemical Engg., 2nd Year", "CHE22B008"},
                {"Reyansh Kumar", "Computer Science, 4th Year", "CSE20B056"},
                {"Saanvi Nair", "Biotechnology, 2nd Year", "BIO22B041"},
                {"Arjun Verma", "Electronics & Comm., 3rd Year", "ECE21B027"},
                {"Myra Joshi", "Computer Science, 2nd Year", "CSE22B063"},
                {"Vihaan Rao", "Mechanical Engg., 1st Year", "MEC23B011"},
                {"Aadhya Desai", "Civil Engineering, 4th Year", "CIV20B048"},
                {"Advait Kulkarni", "Computer Science, 3rd Year", "CSE21B090"},
                {"Kiara Menon", "Chemical Engg., 1st Year", "CHE23B005"},
                {"Ayaan Chaudhary", "Biotechnology, 4th Year", "BIO20B022"},
        };
        // Deliberately varied so the high-value gate (score >= 70 for budgets
        // > ₹1000) and the admin dashboard both have something interesting
        // to show: a mix of strong, middling, and weak track records.
        double[] scores = {95, 88, 76, 45, 82, 60, 90, 55, 72, 65, 40, 85, 78, 92, 50};
        int[] completed = {12, 9, 6, 1, 8, 3, 10, 2, 5, 4, 0, 8, 6, 11, 2};
        int[] cancelled = {0, 1, 2, 3, 1, 4, 0, 3, 2, 3, 5, 1, 1, 0, 4};
        int[] disputesLost = {0, 0, 1, 1, 0, 1, 0, 2, 0, 1, 1, 0, 0, 0, 1};
        Double[] avgRating = {4.9, 4.7, 4.2, 3.5, 4.5, 3.8, 4.8, 3.6, 4.3, 4.0, null, 4.6, 4.4, 4.9, 3.9};

        List<User> students = new ArrayList<>();
        for (int i = 0; i < profiles.length; i++) {
            String fullName = profiles[i][0];
            String branchYear = profiles[i][1];
            String studentIdNumber = profiles[i][2];

            User student = createUser(
                    "student" + (i + 1) + "@campus.edu",
                    "+9190000000" + String.format("%02d", i + 10),
                    fullName,
                    "State University of Technology",
                    studentIdNumber,
                    studentRole,
                    DEMO_PASSWORD
            );
            verifyStudent(student, branchYear, admin);
            seedTrustScore(student, scores[i], completed[i], cancelled[i], disputesLost[i], avgRating[i]);
            students.add(student);
        }
        return students;
    }

    private User createUser(String email, String phone, String fullName, String campusId,
                             String studentIdNumber, Role role, String rawPassword) {
        User user = User.builder()
                .email(email)
                .phone(phone)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName)
                .campusId(campusId)
                .studentIdNumber(studentIdNumber)
                .emailVerified(true)
                .phoneVerified(true)
                .active(true)
                .locked(false)
                .build();
        user.addRole(role);
        return userRepository.save(user);
    }

    private void verifyStudent(User student, String campusName, User admin) {
        StudentVerification verification = StudentVerification.builder()
                .user(student)
                .campusName(campusName)
                .studentIdDocumentUrl("https://placehold.co/600x400?text=Student+ID")
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(admin)
                .verifiedAt(Instant.now().minus(30, ChronoUnit.DAYS))
                .build();
        verificationRepository.save(verification);
    }

    private void seedTrustScore(User user, double score, int completed, int cancelled, int disputesLost, Double avgRating) {
        TrustScore trustScore = TrustScore.builder()
                .user(user)
                .score(BigDecimal.valueOf(score))
                .totalTasksCompleted(completed)
                .totalTasksCancelled(cancelled)
                .totalDisputesLost(disputesLost)
                .averageRating(avgRating != null ? BigDecimal.valueOf(avgRating) : null)
                .lastUpdatedAt(Instant.now())
                .build();
        trustScoreRepository.save(trustScore);
    }

    // ------------------------------------------------------------------
    // Requests
    // ------------------------------------------------------------------

    private Category category(String slug) {
        return categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalStateException(
                        "Category '" + slug + "' missing — was V1's category seed applied?"));
    }

    private Request buildRequest(User requester, Category category, String title, String description,
                                  BigDecimal itemBudget, BigDecimal reward, String location,
                                  RequestStatus status, User helper) {
        Request request = Request.builder()
                .requester(requester)
                .category(category)
                .title(title)
                .description(description)
                .maxItemBudget(itemBudget)
                .helperReward(reward)
                .totalAmount(itemBudget.add(reward))
                .currency("INR")
                .campusHandoverLocation(location)
                .deadline(Instant.now().plus(3, ChronoUnit.DAYS))
                .status(status)
                .helper(helper)
                .build();
        return requestRepository.save(request);
    }

    private PaymentTransaction buildEscrow(Request request, EscrowStatus status, User helper) {
        PaymentTransaction txn = PaymentTransaction.builder()
                .request(request)
                .requester(request.getRequester())
                .helper(helper)
                .itemAmount(request.getMaxItemBudget())
                .rewardAmount(request.getHelperReward())
                .totalAmount(request.getTotalAmount())
                .currency(request.getCurrency())
                .escrowStatus(status)
                .gatewayOrderId("seed_order_" + UUID.randomUUID())
                .gatewayPaymentId(status != EscrowStatus.INITIATED ? "seed_pay_" + UUID.randomUUID() : null)
                .heldAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .releasedAt(status == EscrowStatus.RELEASED_TO_HELPER ? Instant.now().minus(6, ChronoUnit.HOURS) : null)
                .build();
        PaymentTransaction saved = paymentTransactionRepository.save(txn);
        request.setEscrowPaymentId(saved.getId());
        requestRepository.save(request);
        return saved;
    }

    private TaskAssignment buildAssignment(Request request, User helper, RequestStatus status) {
        TaskAssignment assignment = TaskAssignment.builder()
                .request(request)
                .helper(helper)
                .status(status)
                .itemBudgetAmount(request.getMaxItemBudget())
                .acceptedAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .actualHandoverAt(status == RequestStatus.COMPLETED ? Instant.now().minus(6, ChronoUnit.HOURS) : null)
                .build();
        TaskAssignment saved = taskAssignmentRepository.save(assignment);
        recordHistory(saved, null, RequestStatus.ACCEPTED, helper, "Helper accepted the request.");
        return saved;
    }

    private void recordHistory(TaskAssignment assignment, RequestStatus from, RequestStatus to, User changedBy, String note) {
        taskStatusHistoryRepository.save(TaskStatusHistory.builder()
                .taskAssignment(assignment)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(changedBy)
                .note(note)
                .build());
    }

    private ChatConversation buildConversation(Request request, TaskAssignment assignment, User helper) {
        ChatConversation conversation = ChatConversation.builder()
                .request(request)
                .taskAssignment(assignment)
                .requester(request.getRequester())
                .helper(helper)
                .active(true)
                .build();
        return chatConversationRepository.save(conversation);
    }

    private void buildMessage(ChatConversation conversation, User sender, MessageType type, String content) {
        chatMessageRepository.save(ChatMessage.builder()
                .conversation(conversation)
                .sender(sender)
                .messageType(type)
                .content(content)
                .build());
    }

    private void createOpenRequest(User requester, Category category, String title, String description,
                                    BigDecimal itemBudget, BigDecimal reward, String location) {
        Request request = buildRequest(requester, category, title, description, itemBudget, reward, location,
                RequestStatus.OPEN, null);
        buildEscrow(request, EscrowStatus.HELD_IN_ESCROW, null);
    }

    private void createInTransitRequest(User requester, User helper, Category category, String title,
                                         String description, BigDecimal itemBudget, BigDecimal reward,
                                         String location, BigDecimal actualAmount, String shopName) {
        Request request = buildRequest(requester, category, title, description, itemBudget, reward, location,
                RequestStatus.IN_TRANSIT, helper);
        buildEscrow(request, EscrowStatus.HELD_IN_ESCROW, helper);

        TaskAssignment assignment = buildAssignment(request, helper, RequestStatus.IN_TRANSIT);
        recordHistory(assignment, RequestStatus.ACCEPTED, RequestStatus.PURCHASED, helper, "Item purchased.");
        recordHistory(assignment, RequestStatus.PURCHASED, RequestStatus.IN_TRANSIT, helper, "Helper is en route to campus.");

        purchaseReceiptRepository.save(PurchaseReceipt.builder()
                .taskAssignment(assignment)
                .helper(helper)
                .receiptImageUrl("https://placehold.co/600x800?text=Receipt")
                .productPhotoUrl("https://placehold.co/600x600?text=Item+Photo")
                .actualAmount(actualAmount)
                .shopName(shopName)
                .purchasedAt(Instant.now().minus(4, ChronoUnit.HOURS))
                .verified(false)
                .build());

        ChatConversation conversation = buildConversation(request, assignment, helper);
        buildMessage(conversation, helper, MessageType.SYSTEM, "Helper accepted the request — say hello!");
        buildMessage(conversation, requester, MessageType.TEXT, "Thanks for picking this up! Let me know once you're close.");
        buildMessage(conversation, helper, MessageType.SYSTEM, "Receipt uploaded — the helper bought the item and uploaded the bill.");
        buildMessage(conversation, helper, MessageType.TEXT, "On my way now, should be there in 20 minutes.");
    }

    private void createCompletedRequest(User requester, User helper, Category category, String title,
                                         String description, BigDecimal itemBudget, BigDecimal reward,
                                         String location, BigDecimal actualAmount, String shopName,
                                         int requesterRatingOfHelper, int helperRatingOfRequester,
                                         String requesterFeedback, String helperFeedback) {
        Request request = buildRequest(requester, category, title, description, itemBudget, reward, location,
                RequestStatus.COMPLETED, helper);
        buildEscrow(request, EscrowStatus.RELEASED_TO_HELPER, helper);

        TaskAssignment assignment = buildAssignment(request, helper, RequestStatus.COMPLETED);
        recordHistory(assignment, RequestStatus.ACCEPTED, RequestStatus.PURCHASED, helper, "Item purchased.");
        recordHistory(assignment, RequestStatus.PURCHASED, RequestStatus.IN_TRANSIT, helper, "Helper is en route to campus.");
        recordHistory(assignment, RequestStatus.IN_TRANSIT, RequestStatus.READY_FOR_HANDOVER, helper, "Helper has arrived at the handover point.");
        recordHistory(assignment, RequestStatus.READY_FOR_HANDOVER, RequestStatus.COMPLETED, helper, "Handover OTP verified; funds released.");

        purchaseReceiptRepository.save(PurchaseReceipt.builder()
                .taskAssignment(assignment)
                .helper(helper)
                .receiptImageUrl("https://placehold.co/600x800?text=Receipt")
                .productPhotoUrl("https://placehold.co/600x600?text=Item+Photo")
                .actualAmount(actualAmount)
                .shopName(shopName)
                .purchasedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .verified(true)
                .build());

        // A VERIFIED OTP log, as if the handover genuinely happened.
        handoverOtpRepository.save(HandoverOtp.builder()
                .taskAssignment(assignment)
                .otpCodeHash(passwordEncoder.encode("123456"))
                .status(OtpStatus.VERIFIED)
                .attempts((short) 1)
                .maxAttempts((short) 3)
                .expiresAt(Instant.now().minus(6, ChronoUnit.HOURS).plus(30, ChronoUnit.MINUTES))
                .verifiedAt(Instant.now().minus(6, ChronoUnit.HOURS))
                .build());

        // Mutual ratings.
        ratingRepository.save(Rating.builder()
                .task(assignment).rater(requester).ratedUser(helper)
                .ratingStars((short) requesterRatingOfHelper).feedback(requesterFeedback)
                .build());
        ratingRepository.save(Rating.builder()
                .task(assignment).rater(helper).ratedUser(requester)
                .ratingStars((short) helperRatingOfRequester).feedback(helperFeedback)
                .build());

        // Wallet credit to match the RELEASED_TO_HELPER escrow state.
        User helperEntity = userRepository.findById(helper.getId()).orElseThrow();
        helperEntity.setWalletBalance(helperEntity.getWalletBalance().add(request.getTotalAmount()));
        userRepository.save(helperEntity);

        ChatConversation conversation = buildConversation(request, assignment, helper);
        buildMessage(conversation, helper, MessageType.SYSTEM, "Helper accepted the request — say hello!");
        buildMessage(conversation, helper, MessageType.SYSTEM, "Receipt uploaded — the helper bought the item and uploaded the bill.");
        buildMessage(conversation, helper, MessageType.SYSTEM, "Ready for handover — the helper has arrived at the pickup spot.");
        buildMessage(conversation, helper, MessageType.SYSTEM, "Payout released — the handover is complete. \uD83C\uDF89");
    }

    private void createDisputedRequest(User requester, User helper, Category category, String title,
                                        String description, BigDecimal itemBudget, BigDecimal reward,
                                        String location, DisputeReason reason, String disputeDescription) {
        Request request = buildRequest(requester, category, title, description, itemBudget, reward, location,
                RequestStatus.DISPUTED, helper);
        buildEscrow(request, EscrowStatus.DISPUTED, helper);

        TaskAssignment assignment = buildAssignment(request, helper, RequestStatus.DISPUTED);
        recordHistory(assignment, RequestStatus.ACCEPTED, RequestStatus.PURCHASED, helper, "Item purchased.");
        recordHistory(assignment, RequestStatus.PURCHASED, RequestStatus.DISPUTED, requester, "Dispute raised: " + reason + ".");

        purchaseReceiptRepository.save(PurchaseReceipt.builder()
                .taskAssignment(assignment)
                .helper(helper)
                .receiptImageUrl("https://placehold.co/600x800?text=Receipt")
                .productPhotoUrl("https://placehold.co/600x600?text=Item+Photo")
                .actualAmount(itemBudget.subtract(BigDecimal.TEN))
                .shopName("Campus Market")
                .purchasedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .verified(false)
                .build());

        Dispute dispute = disputeRepository.save(Dispute.builder()
                .task(assignment)
                .raisedBy(requester)
                .againstUser(helper)
                .reason(reason)
                .description(disputeDescription)
                .status(DisputeStatus.OPEN)
                .build());

        disputeEvidenceRepository.save(DisputeEvidence.builder()
                .dispute(dispute)
                .uploadedBy(requester)
                .evidenceUrl("https://placehold.co/600x400?text=Evidence+Photo+1")
                .description("Photo of the item as received.")
                .build());
        disputeEvidenceRepository.save(DisputeEvidence.builder()
                .dispute(dispute)
                .uploadedBy(requester)
                .evidenceUrl("https://placehold.co/600x400?text=Evidence+Photo+2")
                .description("Close-up showing the issue.")
                .build());

        ChatConversation conversation = buildConversation(request, assignment, helper);
        buildMessage(conversation, helper, MessageType.SYSTEM, "Helper accepted the request — say hello!");
        buildMessage(conversation, requester, MessageType.SYSTEM,
                "A dispute has been raised (" + reason + "). Funds are on hold pending admin review.");
    }
}
