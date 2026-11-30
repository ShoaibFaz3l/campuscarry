package com.campuscarry.auth;

import com.campuscarry.request.entity.Category;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.exception.HelperNotVerifiedException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Confirms the student-verification gate on {@link RequestService#acceptRequest}
 * actually blocks unverified accounts — and, as a contrasting positive case,
 * that a verified student's identical attempt succeeds.
 */
class AuthSecurityTest extends AbstractIntegrationTest {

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
    void unverifiedStudentCannotAcceptARequest() {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
        Category category = categoryRepository.findAllByActiveTrueOrderByNameAsc().get(0);

        User requester = createUser("auth-requester-1@test.com", studentRole);
        User unverifiedHelper = createUser("auth-unverified-helper@test.com", studentRole);
        // Deliberately no StudentVerification row for unverifiedHelper.

        Request request = createOpenRequest(requester, category, "Unverified-Gate Test Item");

        assertThatThrownBy(() -> requestService.acceptRequest(request.getId(), unverifiedHelper.getId()))
                .isInstanceOf(HelperNotVerifiedException.class);

        Request refreshed = requestRepository.findById(request.getId()).orElseThrow();
        assertThat(refreshed.getStatus())
                .as("a rejected accept attempt must not change the request's status")
                .isEqualTo(RequestStatus.OPEN);
        assertThat(refreshed.getHelper()).isNull();
    }

    @Test
    void verifiedStudentCanAcceptTheSameKindOfRequest() {
        Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
        Category category = categoryRepository.findAllByActiveTrueOrderByNameAsc().get(0);

        User requester = createUser("auth-requester-2@test.com", studentRole);
        User verifiedHelper = createUser("auth-verified-helper@test.com", studentRole);
        verifyStudent(verifiedHelper);

        Request request = createOpenRequest(requester, category, "Verified-Gate Test Item");

        requestService.acceptRequest(request.getId(), verifiedHelper.getId());

        Request refreshed = requestRepository.findById(request.getId()).orElseThrow();
        assertThat(refreshed.getStatus()).isEqualTo(RequestStatus.ACCEPTED);
        assertThat(refreshed.getHelper()).isNotNull();
        assertThat(refreshed.getHelper().getId()).isEqualTo(verifiedHelper.getId());
    }

    private Request createOpenRequest(User requester, Category category, String title) {
        Request request = Request.builder()
                .requester(requester)
                .category(category)
                .title(title)
                .description("A request used by AuthSecurityTest.")
                .maxItemBudget(new BigDecimal("300.00"))
                .helperReward(new BigDecimal("20.00"))
                .totalAmount(new BigDecimal("320.00"))
                .currency("INR")
                .campusHandoverLocation("Test Gate")
                .deadline(Instant.now().plus(1, ChronoUnit.DAYS))
                .status(RequestStatus.OPEN)
                .build();
        return requestRepository.save(request);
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
}
