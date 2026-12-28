package com.lumora.service;

import com.lumora.dto.SaleInput;
import com.lumora.entity.*;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SaleOperations {
    private final SaleRepository sales;
    private final ProductRepository products;
    private final StoreRepository stores;
    private final TenantContext tenant;

    public record LineView(
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal discount,
            BigDecimal tax,
            BigDecimal total) {}

    public record View(
            Long id,
            LocalDateTime saleDate,
            SaleType saleType,
            String paymentMethod,
            Long storeId,
            BigDecimal subtotal,
            BigDecimal tax,
            BigDecimal total,
            List<LineView> items) {}

    @Transactional(readOnly = true)
    public List<View> list() {
        return sales.findAllByStore_Company_Id(tenant.companyId()).stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public View get(Long id) {
        return dto(require(id));
    }

    public View create(SaleInput input) {
        Sale sale = new Sale();
        sale.setCreatedAt(LocalDateTime.now());
        return save(sale, input);
    }

    public View update(Long id, SaleInput input) {
        return save(require(id), input);
    }

    public void delete(Long id) {
        sales.delete(require(id));
    }

    public List<View> importSales(List<SaleInput> inputs) {
        return inputs.stream().map(this::create).toList();
    }

    private Sale require(Long id) {
        return sales.findByIdAndStore_Company_Id(id, tenant.companyId())
                .orElseThrow(TenantErrors::missing);
    }

    private View save(Sale sale, SaleInput input) {
        Store store =
                stores.findByIdAndCompany_Id(input.storeId(), tenant.companyId())
                        .orElseThrow(TenantErrors::missing);
        if (!Boolean.TRUE.equals(store.getActive()))
            throw TenantErrors.invalid("Store is inactive");
        sale.setStore(store);
        sale.setSaleDate(input.saleDate());
        sale.setSaleType(input.saleType());
        sale.setPaymentMethod(input.paymentMethod());
        sale.getItems().clear();
        BigDecimal subtotal = BigDecimal.ZERO, tax = BigDecimal.ZERO;
        for (var line : input.items()) {
            Product product =
                    products.findByIdAndCompany_Id(line.productId(), tenant.companyId())
                            .orElseThrow(TenantErrors::missing);
            BigDecimal net =
                    line.unitPrice()
                            .multiply(BigDecimal.valueOf(line.quantity()))
                            .subtract(line.discount());
            if (net.signum() < 0)
                throw TenantErrors.invalid("Line discount exceeds its gross value");
            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(product);
            item.setQuantity(line.quantity());
            item.setUnitPrice(line.unitPrice());
            item.setDiscount(line.discount());
            item.setTax(line.tax());
            item.setTotal(net.add(line.tax()));
            sale.getItems().add(item);
            subtotal = subtotal.add(net);
            tax = tax.add(line.tax());
        }
        sale.setSubtotal(subtotal);
        sale.setTax(tax);
        sale.setTotal(subtotal.add(tax));
        return dto(sales.saveAndFlush(sale));
    }

    private View dto(Sale s) {
        return new View(
                s.getId(),
                s.getSaleDate(),
                s.getSaleType(),
                s.getPaymentMethod(),
                s.getStore().getId(),
                s.getSubtotal(),
                s.getTax(),
                s.getTotal(),
                s.getItems().stream()
                        .map(
                                i ->
                                        new LineView(
                                                i.getProduct().getId(),
                                                i.getProduct().getName(),
                                                i.getQuantity(),
                                                i.getUnitPrice(),
                                                i.getDiscount(),
                                                i.getTax(),
                                                i.getTotal()))
                        .toList());
    }
}
