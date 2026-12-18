package com.krishinova.backend.util;

import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class FarmerLookupHelper {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final FarmRepository farmRepository;

    public FarmerLookupHelper(UserRepository userRepository, FarmRepository farmRepository) {
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
    }

    public static AuthenticatedUser requirePrincipal(AuthenticatedUser principal) {
        if (principal == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return principal;
    }

    public static Pageable safePage(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize);
    }

    public User requireActiveUser(String email) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }
        return user;
    }

    public Farm requireOwnedFarm(Long farmId, Long farmerId) {
        return farmRepository.findByIdAndFarmerId(farmId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm not found"));
    }
}
