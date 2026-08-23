package com.lumora.service;

import com.lumora.entity.SaleItem;
import com.lumora.repository.SaleItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SaleItemService {

    private final SaleItemRepository saleItemRepository;

    public SaleItemService(SaleItemRepository saleItemRepository) {
        this.saleItemRepository = saleItemRepository;
    }

    public List<SaleItem> findAll() {
        return saleItemRepository.findAll();
    }

    public Optional<SaleItem> findById(Long id) {
        return saleItemRepository.findById(id);
    }

    public SaleItem save(SaleItem saleItem) {
        return saleItemRepository.save(saleItem);
    }

    public void deleteById(Long id) {
        saleItemRepository.deleteById(id);
    }
}