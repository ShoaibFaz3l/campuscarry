package com.campuscarry.request.mapper;

import com.campuscarry.request.dto.CategoryResponse;
import com.campuscarry.request.dto.RequestDetailResponse;
import com.campuscarry.request.dto.RequestSummaryResponse;
import com.campuscarry.request.entity.Request;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.user.entity.User;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class RequestMapper {

    public CategoryResponse toCategoryResponse(Request request) {
        var category = request.getCategory();
        return new CategoryResponse(category.getId(), category.getName(), category.getSlug(), category.getDescription());
    }

    public RequestSummaryResponse toSummaryResponse(Request request, TrustScore requesterTrust) {
        User requester = request.getRequester();
        return new RequestSummaryResponse(
                request.getId(),
                request.getTitle(),
                request.getBrandModel(),
                toCategoryResponse(request),
                request.getMaxItemBudget(),
                request.getHelperReward(),
                request.getTotalAmount(),
                request.getCurrency(),
                request.getCampusHandoverLocation(),
                request.getDeadline(),
                request.getStatus(),
                request.getPaymentMethod(),
                request.isReceiptRequired(),
                requester.getId(),
                requester.getFullName(),
                trustScoreOrDefault(requesterTrust),
                request.getCreatedAt()
        );
    }

    public RequestDetailResponse toDetailResponse(Request request, TrustScore requesterTrust) {
        User requester = request.getRequester();
        User helper = request.getHelper();

        return new RequestDetailResponse(
                request.getId(),
                request.getTitle(),
                request.getDescription(),
                request.getBrandModel(),
                toCategoryResponse(request),
                request.getMaxItemBudget(),
                request.getHelperReward(),
                request.getTotalAmount(),
                request.getCurrency(),
                request.getPreferredShop(),
                request.getCampusHandoverLocation(),
                request.getDeadline(),
                request.getStatus(),
                request.getPaymentMethod(),
                request.isReceiptRequired(),
                requester.getId(),
                requester.getFullName(),
                trustScoreOrDefault(requesterTrust),
                helper != null ? helper.getId() : null,
                helper != null ? helper.getFullName() : null,
                request.getCancellationReason(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }

    private BigDecimal trustScoreOrDefault(TrustScore trustScore) {
        return trustScore != null ? trustScore.getScore() : BigDecimal.ZERO;
    }
}
