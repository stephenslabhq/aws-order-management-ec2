package com.chamtech.orders.customer.application;

import com.chamtech.orders.customer.api.CustomerRequest;
import com.chamtech.orders.customer.api.CustomerResponse;
import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.customer.persistence.CustomerRepository;
import com.chamtech.orders.shared.api.PageResponse;
import com.chamtech.orders.shared.error.ConflictException;
import com.chamtech.orders.shared.error.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);
        CustomerEntity customer = new CustomerEntity(
                request.name().trim(),
                email,
                normalizeNullable(request.phone())
        );
        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(Pageable pageable) {
        Page<CustomerResponse> page = customerRepository.findAll(pageable).map(this::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest request) {
        CustomerEntity customer = find(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, id);
        customer.update(request.name().trim(), email, normalizeNullable(request.phone()));
        return toResponse(customer);
    }

    @Transactional
    public CustomerResponse deactivate(UUID id) {
        CustomerEntity customer = find(id);
        customer.deactivate();
        return toResponse(customer);
    }

    private CustomerEntity find(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CUSTOMER_NOT_FOUND", "Customer was not found"));
    }

    private void ensureEmailAvailable(String email, UUID currentId) {
        boolean exists = currentId == null
                ? customerRepository.existsByEmailIgnoreCase(email)
                : customerRepository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (exists) {
            throw new ConflictException("CUSTOMER_EMAIL_ALREADY_EXISTS", "A customer with this email already exists");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private CustomerResponse toResponse(CustomerEntity customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}

