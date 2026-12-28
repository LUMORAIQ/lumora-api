# Migration and security note

The original main branch is preserved. Back up your existing database before trying this branch. Start with a new development database, or the isolated H2 demo profile.

The source previously contained a fixed signing secret and database credential and automatically created an account with a fixed password. Treat any previously used secret/password as exposed; rotate it in your environment, revoke prior credentials and tokens and do not reuse it. This change removes those values from active source but does not erase the existing Git history. Do not push actual credentials into .env or application properties.

Model changes:
- Department gains company_id. Existing department rows with no company are intentionally not visible to any tenant. Assign a company only after reviewing user ownership; split shared departments per company first, update users, then enforce NOT NULL.
- Product SKU uniqueness is company-scoped for fresh installations. An existing global unique constraint can remain when Hibernate updates the schema. Review and remove only the old global constraint once company+SKU uniqueness is confirmed.
- Inventory enforces a unique store+product pair for fresh installs. Resolve duplicates and inconsistent cross-company relations before migration.
- Product gains an optional category; existing rows remain valid. InventoryMovement adds an append-only, tenant-scoped stock movement ledger; existing balances are not retroactively reconstructed. Historical movements preserve snapshot labels even when a product or stock row is removed.
- KpiTarget adds a unique company+period record.
- Sale create/update now takes saleDate, saleType, paymentMethod, storeId and items (productId, quantity, unitPrice, discount, tax). The API calculates subtotal, tax and total. Direct SaleItem mutation is no longer exposed.
- Company creation/deletion and role mutations are not exposed to tenants. Operator provisioning is explicit.
- User creation now requires password and valid same-company relationships; password hashing is BCrypt.

A production migration should be authored and executed against a reviewed backup (prefer Flyway and ddl-auto=validate). This branch keeps Hibernate update for the local/dev portfolio workflow, not a guarantee of migrating legacy business data.
