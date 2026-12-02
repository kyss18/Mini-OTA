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

// Filters for GET /api/v1/admin/users (UserService.searchUsers). Plain
// MySQL + Criteria API, no Elasticsearch.
public final class UserSpecification {
    private static final char LIKE_ESCAPE = '\\';

    private UserSpecification() {
    }

    // callerLevel: the caller's Role.level. Same visibility rule as the old
    // findAllByEffectiveRoleLevelGreaterThan — INNER join on the role, only
    // users with role.level > callerLevel (smaller level = stronger rank), so
    // role-less users stay hidden. The request filters are AND-ed on top.
    public static Specification<User> search(UserSearchRequest req, Integer callerLevel) {
        return (root, query, cb) -> {
            // Fetch-join the role on the page query (ResUser maps roleId/roleName
            // -> avoids N+1); the count query can't fetch, so plain join there.
            // The same join is reused for every role predicate below.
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
                    // Contains match. Without '@' the text must sit in the part
                    // before '@' ("113" finds utkim113@gmail.com, but "gmail"
                    // does not match every gmail user — that is emailDomain's
                    // job). With '@' typed, match anywhere in the full email.
                    String pattern = raw.contains("@") ? "%" + name + "%" : "%" + name + "%@%";
                    predicates.add(cb.like(cb.lower(root.get("email")), pattern, LIKE_ESCAPE));
                }

                if (StringUtils.hasText(req.getEmailDomain())) {
                    String domain = req.getEmailDomain().trim().toLowerCase(Locale.ROOT);
                    if (domain.startsWith("@")) {
                        domain = domain.substring(1);
                    }
                    // "@" alone -> nothing left to filter on, ignore like a blank value.
                    if (!domain.isEmpty()) {
                        // Anchored on '@' so the domain matches exactly:
                        // "company.vn" must not match "hr@mail.company.vn".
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

    // Escape the LIKE wildcards so user input is matched literally
    // ("a_b" must not match "abc", "a%" must not match everything).
    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
