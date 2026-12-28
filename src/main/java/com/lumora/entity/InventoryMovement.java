package com.lumora.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** An immutable event with snapshots of labels, retained even when a stock row is deleted. */
@Entity
@Table(name = "inventory_movements", indexes = @Index(columnList = "company_id, occurred_at"))
@Getter
@Setter
public class InventoryMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private Long companyId;

    @Column(nullable = false, updatable = false)
    private Long inventoryId;

    @Column(nullable = false, updatable = false)
    private Long storeId;

    @Column(nullable = false, updatable = false, length = 100)
    private String store;

    @Column(nullable = false, updatable = false)
    private Long productId;

    @Column(nullable = false, updatable = false, length = 150)
    private String product;

    @Column(nullable = false, updatable = false)
    private int previousQuantity;

    @Column(nullable = false, updatable = false)
    private int currentQuantity;

    @Column(nullable = false, updatable = false)
    private int delta;

    @Column(nullable = false, updatable = false, length = 20)
    private String movementType;

    @Column(nullable = false, updatable = false, length = 250)
    private String reason;

    @Column(nullable = false, updatable = false, length = 150)
    private String actor;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private LocalDateTime occurredAt;

    public static InventoryMovement record(
            Inventory stock, int before, int after, String type, String reason, String actor) {
        InventoryMovement event = new InventoryMovement();
        event.setCompanyId(stock.getStore().getCompany().getId());
        event.setInventoryId(stock.getId());
        event.setStoreId(stock.getStore().getId());
        event.setStore(stock.getStore().getName());
        event.setProductId(stock.getProduct().getId());
        event.setProduct(stock.getProduct().getName());
        event.setPreviousQuantity(before);
        event.setCurrentQuantity(after);
        event.setDelta(after - before);
        event.setMovementType(type);
        event.setReason(reason);
        event.setActor(actor);
        event.setOccurredAt(LocalDateTime.now());
        return event;
    }
}
