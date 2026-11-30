package com.campuscarry.request;

import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.entity.Category;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.RequestAlreadyAcceptedException;
import com.campuscarry.request.repository.CategoryRepository;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.request.service.RequestService;
import com.campuscarry.support.AbstractIntegrationTest;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the atomic {@code UPDATE requests SET status='ACCEPTED', ...
 * WHERE status='OPEN'} native query (see {@code RequestRepository#acceptIfOpen})
 * is actually safe under real concurrency, not just "safe on paper" — 5
 * threads hit {@link RequestService#acceptRequest} for the same request at
 * (as close as the JVM allows to) the same instant.
 */
class RequestAcceptanceConcurrencyTest extends AbstractIntegrationTest {

    private static final int HELPER_COUNT = 5;

    @Autowired
    private RequestService requestService;
    @Autowired
    private RequestRepository requestRepository;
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
    void exactlyOneHelperWinsWhenFiveThreadsAcceptTheSameRequestSimultaneously() throws InterruptedException {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
        Category category = categoryRepository.findAllByActiveTrueOrderByNameAsc().get(0);

        User requester = createUser("requester@concurrency.test", studentRole);

        List<User> helpers = new ArrayList<>();
        for (int i = 0; i < HELPER_COUNT; i++) {
            User helper = createUser("helper" + i + "@concurrency.test", studentRole);
            verifyStudent(helper);
            helpers.add(helper);
        }

        // Budget kept under ₹1000 so the high-value trust-score gate (Phase 5)
        // never enters into it — this test is purely about the atomic claim.
        Request request = Request.builder()
                .requester(requester)
                .category(category)
                .title("Concurrency Test Item")
                .description("A request used to test concurrent acceptance.")
                .maxItemBudget(new BigDecimal("500.00"))
                .helperReward(new BigDecimal("50.00"))
                .totalAmount(new BigDecimal("550.00"))
                .currency("INR")
                .campusHandoverLocation("Test Gate")
                .deadline(Instant.now().plus(1, ChronoUnit.DAYS))
                .status(RequestStatus.OPEN)
                .build();
        Request saved = requestRepository.save(request);

        ExecutorService executor = Executors.newFixedThreadPool(HELPER_COUNT);
        CountDownLatch readyLatch = new CountDownLatch(HELPER_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);

        List<CompletableFuture<Outcome>> futures = helpers.stream()
                .map(helper -> CompletableFuture.supplyAsync(() -> {
                    readyLatch.countDown();
                    awaitUninterruptibly(startLatch);
                    try {
                        RequestDetailResponse response = requestService.acceptRequest(saved.getId(), helper.getId());
                        return new Outcome(true, response.helperId());
                    } catch (RequestAlreadyAcceptedException ex) {
                        return new Outcome(false, null);
                    }
                }, executor))
                .toList();

        // Give every thread a chance to reach the starting line before releasing them together.
        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();

        List<Outcome> outcomes = futures.stream().map(CompletableFuture::join).toList();
        executor.shutdown();

        long successCount = outcomes.stream().filter(o -> o.succeeded).count();
        long alreadyAcceptedCount = outcomes.stream().filter(o -> !o.succeeded).count();

        assertThat(successCount)
                .as("exactly one of the %d concurrent accept attempts should succeed", HELPER_COUNT)
                .isEqualTo(1);
        assertThat(alreadyAcceptedCount)
                .as("the other %d attempts should all be rejected as already accepted", HELPER_COUNT - 1)
                .isEqualTo(HELPER_COUNT - 1);

        Request refreshed = requestRepository.findById(saved.getId()).orElseThrow();
        assertThat(refreshed.getStatus()).isEqualTo(RequestStatus.ACCEPTED);
        assertThat(refreshed.getHelper()).isNotNull();

        // The winning helper recorded in the DB must match the one that got a successful response.
        String winningHelperId = outcomes.stream()
                .filter(o -> o.succeeded)
                .findFirst()
                .orElseThrow()
                .helperId
                .toString();
        assertThat(refreshed.getHelper().getId().toString()).isEqualTo(winningHelperId);
    }

    private void awaitUninterruptibly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private User createUser(String email, Role role) {
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode("Test@1234"))
                .fullName("Test User " + email)
                .emailVerified(true)
                .active(true)
                .build();
        user.addRole(role);
        return userRepository.save(user);
    }

    private void verifyStudent(User user) {
        verificationRepository.save(StudentVerification.builder()
                .user(user)
                .campusName("Test Campus")
                .studentIdDocumentUrl("https://placehold.co/400x300")
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedAt(Instant.now())
                .build());
    }

    private record Outcome(boolean succeeded, java.util.UUID helperId) {
    }
}
