package com.campuscarry.payment;

import com.campuscarry.handover.dto.GenerateOtpResponse;
import com.campuscarry.handover.service.HandoverOtpService;
import com.campuscarry.payment.dto.CheckoutResponse;
import com.campuscarry.payment.dto.PaymentOutcome;
import com.campuscarry.payment.dto.SimulatePaymentRequest;
import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.payment.entity.PaymentTransaction;
import com.campuscarry.payment.repository.PaymentTransactionRepository;
import com.campuscarry.payment.service.PaymentTransactionService;
import com.campuscarry.request.dto.CreateRequestRequest;
import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.entity.Category;
import com.campuscarry.request.repository.CategoryRepository;
import com.campuscarry.request.service.RequestService;
import com.campuscarry.support.AbstractIntegrationTest;
import com.campuscarry.task.service.TaskLifecycleService;
import com.campuscarry.user.entity.Role;
import com.campuscarry.user.entity.RoleName;
import com.campuscarry.user.entity.StudentVerification;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.entity.VerificationStatus;
import com.campuscarry.user.repository.RoleRepository;
import com.campuscarry.user.repository.StudentVerificationRepository;
import com.campuscarry.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Walks the full escrow lifecycle end to end through the real service layer:
 * <ol>
 *   <li><b>Stage 1 — hold:</b> checkout creates an INITIATED order; a
 *       simulated gateway SUCCESS event moves it to HELD_IN_ESCROW and
 *       flips the request PENDING_PAYMENT → OPEN. No funds move to anyone
 *       yet — that's the whole point of escrow.</li>
 *   <li><b>Stage 2 — release:</b> after acceptance and the full task
 *       lifecycle, a verified handover OTP releases the complete
 *       item + reward total to the helper's wallet in one atomic step, per
 *       CampusCarry's "full amount on handover" business rule (Phase 3).</li>
 * </ol>
 */
class EscrowPaymentFlowTest extends AbstractIntegrationTest {

    @Autowired
    private RequestService requestService;
    @Autowired
    private PaymentTransactionService paymentTransactionService;
    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;
    @Autowired
    private TaskLifecycleService taskLifecycleService;
    @Autowired
    private HandoverOtpService handoverOtpService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private StudentVerificationRepository verificationRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void escrowIsHeldOnPaymentSuccessThenFullyReleasedOnVerifiedHandoverOtp() {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
        Category category = categoryRepository.findAllByActiveTrueOrderByNameAsc().get(0);

        User requester = createVerifiedUser("escrow-requester@test.com", studentRole);
        User helper = createVerifiedUser("escrow-helper@test.com", studentRole);
        BigDecimal itemBudget = new BigDecimal("800.00");
        BigDecimal reward = new BigDecimal("50.00");
        BigDecimal totalAmount = itemBudget.add(reward);

        // --- Create + checkout (still PENDING_PAYMENT, nothing held yet) ---
        RequestDetailResponse created = requestService.createRequest(requester.getId(), new CreateRequestRequest(
                category.getId(),
                "Escrow Flow Test Item",
                "Used by EscrowPaymentFlowTest to exercise the full hold/release lifecycle.",
                null,
                itemBudget,
                reward,
                null,
                "Test Handover Point",
                Instant.now().plus(2, ChronoUnit.DAYS),
                "INR"
        ));
        UUID requestId = created.id();

        CheckoutResponse checkout = paymentTransactionService.checkout(requestId, requester.getId());
        assertThat(checkout.escrowStatus()).isEqualTo(EscrowStatus.INITIATED);

        // --- Stage 1: simulated gateway SUCCESS -> funds HELD, request becomes OPEN ---
        paymentTransactionService.simulate(requester.getId(),
                new SimulatePaymentRequest(checkout.transactionId(), PaymentOutcome.SUCCESS, null));

        PaymentTransaction afterHold = paymentTransactionRepository.findById(checkout.transactionId()).orElseThrow();
        assertThat(afterHold.getEscrowStatus()).isEqualTo(EscrowStatus.HELD_IN_ESCROW);
        assertThat(afterHold.getHeldAt()).isNotNull();

        BigDecimal helperWalletBeforeRelease = userRepository.findById(helper.getId()).orElseThrow().getWalletBalance();

        // --- Accept, then walk the task lifecycle up to READY_FOR_HANDOVER ---
        requestService.acceptRequest(requestId, helper.getId());
        taskLifecycleService.markPurchased(requestId, helper.getId());
        taskLifecycleService.markInTransit(requestId, helper.getId());
        taskLifecycleService.markReadyForHandover(requestId, helper.getId());

        // --- Stage 2: requester generates the OTP, helper verifies it -> full release ---
        GenerateOtpResponse otp = handoverOtpService.generateOtp(requestId, requester.getId());
        handoverOtpService.verifyOtp(requestId, helper.getId(), otp.otpCode());

        PaymentTransaction afterRelease = paymentTransactionRepository.findById(checkout.transactionId()).orElseThrow();
        assertThat(afterRelease.getEscrowStatus()).isEqualTo(EscrowStatus.RELEASED_TO_HELPER);
        assertThat(afterRelease.getReleasedAt()).isNotNull();

        User helperAfter = userRepository.findById(helper.getId()).orElseThrow();
        assertThat(helperAfter.getWalletBalance())
                .as("the helper's wallet should be credited with the full item + reward amount")
                .isEqualByComparingTo(helperWalletBeforeRelease.add(totalAmount));
    }

    private User createVerifiedUser(String email, Role role) {
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode("Test@1234"))
                .fullName("Test User " + email)
                .emailVerified(true)
                .active(true)
                .build();
        user.addRole(role);
        User saved = userRepository.save(user);

        verificationRepository.save(StudentVerification.builder()
                .user(saved)
                .campusName("Test Campus")
                .studentIdDocumentUrl("https://placehold.co/400x300")
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedAt(Instant.now())
                .build());

        return saved;
    }
}
