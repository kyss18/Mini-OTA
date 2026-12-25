package com.Mini_OTA.rebuild.specification;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.UserSearchRequest;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UserSpecification {
    private static final char LIKE_ESCAPE = '\\';

    private UserSpecification() {
    }

    public static Specification<User> search(UserSearchRequest req, Integer callerLevel) {
        return (root, query, cb) -> {
            Join<User, Role> role;
            if (query != null && !Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                @SuppressWarnings("unchecked")
                Join<User, Role> fetched = (Join<User, Role>) root.<User, Role>fetch("roleEntity", JoinType.INNER);
                role = fetched;
            } else {
                role = root.join("roleEntity", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThan(role.<Integer>get("level"), callerLevel));

            if (req != null) {
                if (StringUtils.hasText(req.getEmailName())) {
                    String raw = req.getEmailName().trim().toLowerCase(Locale.ROOT);
                    String name = escapeLike(raw);
                    String pattern = raw.contains("@") ? "%" + name + "%" : "%" + name + "%@%";
                    predicates.add(cb.like(cb.lower(root.get("email")), pattern, LIKE_ESCAPE));
                }

                if (StringUtils.hasText(req.getEmailDomain())) {
                    String domain = req.getEmailDomain().trim().toLowerCase(Locale.ROOT);
                    if (domain.startsWith("@")) {
                        domain = domain.substring(1);
                    }
                    if (!domain.isEmpty()) {
                        Expression<String> email = cb.lower(cb.trim(root.<String>get("email")));
                        predicates.add(cb.like(email, "%@" + escapeLike(domain), LIKE_ESCAPE));
                    }
                }

                if (req.getRoleId() != null) {
                    predicates.add(cb.equal(role.get("id"), req.getRoleId()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
