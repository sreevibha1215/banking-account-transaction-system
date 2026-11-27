
package com.banking.system.service;

import com.banking.system.entity.Customer;
import com.banking.system.exception.BusinessException;
import com.banking.system.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(
            CustomerRepository customerRepository
    ) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public Customer registerCustomer(
            String fullName,
            String email,
            String phoneNumber,
            String customerType
    ) {

        if (fullName == null || fullName.isBlank()
                || fullName.length() > 100) {
            throw new BusinessException("Invalid full name");
        }

        if (email == null || email.length() > 255
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new BusinessException("Invalid email address");
        }

        if (phoneNumber == null || phoneNumber.isBlank()
                || phoneNumber.length() > 20) {
            throw new BusinessException("Invalid phone number");
        }

        if (!"RESIDENT".equals(customerType)
                && !"NRI".equals(customerType)) {
            throw new BusinessException("Invalid customer type");
        }

        if (customerRepository.existsByEmail(email)) {
            throw new BusinessException(
                    "Email is already registered"
            );
        }

        Customer customer = new Customer(
                fullName,
                email,
                phoneNumber,
                customerType
        );

        return customerRepository.save(customer);
    }

    @Transactional
    public Customer updateKycStatus(
            Long customerId,
            String kycStatus
    ) {

        if (customerId == null || customerId <= 0) {
            throw new BusinessException("Invalid customer ID");
        }

        if (!"VERIFIED".equals(kycStatus)
                && !"REJECTED".equals(kycStatus)) {
            throw new BusinessException("Invalid KYC status");
        }

        Customer customer = customerRepository
                .findById(customerId)
                .orElseThrow(() ->
                        new BusinessException("Customer not found"));

        customer.updateKycStatus(kycStatus);

        return customer;
    }

}
