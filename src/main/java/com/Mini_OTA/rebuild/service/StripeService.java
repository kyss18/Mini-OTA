package com.Mini_OTA.rebuild.service;

import com.stripe.exception.StripeException;
import com.stripe.model.Balance;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Payment.StripeBalanceDTO;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.stripe.exception.StripeException;
import com.stripe.model.Balance;
import com.stripe.model.Customer;
import com.stripe.model.PaymentMethod;
import com.stripe.model.PaymentMethodCollection;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.PaymentMethodListParams;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StripeService {
    private final UserRepository userRepository;

    public StripeService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    public String getOrCreateCustomer() throws StripeException {
        // 1. User đã có Stripe Customer → reuse
        Long userId= JwtUtils.getIdUserLogin();
        User user = userRepository.findById(userId).get();
        if (user.getStripeCustomerId() != null
                && !user.getStripeCustomerId().isBlank()) {
            return user.getStripeCustomerId();
        }
        // 2. Chưa có → tạo Customer bên Stripe
        CustomerCreateParams params =
                CustomerCreateParams.builder()
                        .setEmail(user.getEmail())
                        .setName(user.getFullName())
                        .build();
        Customer customer = Customer.create(params);
        // 3. Lưu cus_xxx vào database của mình
        user.setStripeCustomerId(customer.getId());
        userRepository.save(user);
        // 4. Return để SetupIntent dùng
        return customer.getId();
    }
    public StripeBalanceDTO getPlatformBalance()

            throws StripeException {

        Balance balance = Balance.retrieve();
        Long available = balance.getAvailable()
                .get(0)
                .getAmount();
        Long pending = balance.getPending()
                .get(0)
                .getAmount();
        String currency = balance.getAvailable()
                .get(0)
                .getCurrency();
        Long total = available + pending;
        return new StripeBalanceDTO(
                available,
                pending,
                total,
                currency

        );
    }

    public void removePaymentMethod(String paymentMethodId)
            throws StripeException {
        Long userId = JwtUtils.getIdUserLogin();
        User user = userRepository.findById(userId)
                .orElseThrow();
        String customerId = user.getStripeCustomerId();
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalStateException(
                    "Stripe customer does not exist"
            );
        }
        PaymentMethod paymentMethod =
                PaymentMethod.retrieve(paymentMethodId);
        // Security: card này có thật sự thuộc user đang login không?
        if (!customerId.equals(paymentMethod.getCustomer())) {
            throw new IllegalArgumentException(
                    "Payment method does not belong to this customer"
            );
        }
        // Remove khỏi Stripe Customer
        paymentMethod.detach();
    }

    public List<Map<String, Object>> getPaymentMethods() throws StripeException {

        // 1. Lấy user đang login
        Long userId= JwtUtils.getIdUserLogin();
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found with id: " + userId)
                );
        // 2. Lấy Stripe Customer ID
        String customerId = user.getStripeCustomerId();
        if (customerId == null || customerId.isBlank()) {
            return List.of();
        }
        // 3. Query Stripe
        PaymentMethodListParams params =
                PaymentMethodListParams.builder()
                        .setCustomer(customerId)
                        .setType(PaymentMethodListParams.Type.CARD)
                        .build();
        PaymentMethodCollection paymentMethods =
                PaymentMethod.list(params);
        // 4. Chỉ trả những thông tin FE cần
        return paymentMethods.getData()
                .stream()
                .map(pm -> Map.<String, Object>of(
                        "id", pm.getId(),
                        "brand", pm.getCard().getBrand(),
                        "last4", pm.getCard().getLast4(),
                        "expMonth", pm.getCard().getExpMonth(),
                        "expYear", pm.getCard().getExpYear()
                ))
                .toList();
    }
}
