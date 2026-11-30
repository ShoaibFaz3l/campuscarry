package com.campuscarry.request.scheduler;

import com.campuscarry.payment.service.PaymentService;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.repository.RequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Runs every minute, flipping any OPEN request whose deadline has passed to
 * EXPIRED. Since Phase 3 makes OPEN mean "prepaid and held in escrow", each
 * expiry also triggers a full refund to the requester — the whole point of
 * an unaccepted request timing out is that nobody did any work to be paid
 * for, so the money goes back.
 */
@Component
public class RequestExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(RequestExpirationScheduler.class);

    private final RequestRepository requestRepository;
    private final PaymentService paymentService;

    public RequestExpirationScheduler(RequestRepository requestRepository, PaymentService paymentService) {
        this.requestRepository = requestRepository;
        this.paymentService = paymentService;
    }

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT30S")
    @Transactional
    public void expireOverdueRequests() {
        Instant now = Instant.now();
        List<Request> overdue = requestRepository.findAllByStatusAndDeadlineBefore(RequestStatus.OPEN, now);

        for (Request request : overdue) {
            request.setStatus(RequestStatus.EXPIRED);
            requestRepository.save(request);
            paymentService.refundEscrowToRequester(request.getId(), "Request expired before a helper accepted it.");
        }

        if (!overdue.isEmpty()) {
            log.info("Expired {} overdue OPEN request(s) and refunded their escrow holds", overdue.size());
        }
    }
}
