package com.ecomart.specification;

import com.ecomart.entity.Order;
import com.ecomart.entity.OrderItem;
import com.ecomart.entity.ReturnRequest;
import com.ecomart.entity.enums.ReturnRequestStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Lọc queue return cho Manager/Admin (docs/08 §6.2): theo trạng thái và từ
 * khoá (orderCode / productName).
 */
public class ReturnRequestSpecification {

    public static Specification<ReturnRequest> filterAdminReturns(
            ReturnRequestStatus status,
            String keyword
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Join<ReturnRequest, OrderItem> itemJoin = root.join("orderItem");
                Join<OrderItem, Order> orderJoin = itemJoin.join("order");
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(orderJoin.get("orderCode")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(itemJoin.get("productName")), pattern)
                ));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}