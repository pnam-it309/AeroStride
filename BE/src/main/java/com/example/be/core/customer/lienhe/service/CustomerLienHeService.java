package com.example.be.core.customer.lienhe.service;

import com.example.be.core.customer.lienhe.model.request.CustomerLienHeRequest;
import com.example.be.entity.LienHe;

public interface CustomerLienHeService {
    LienHe submitContact(CustomerLienHeRequest request);
}
