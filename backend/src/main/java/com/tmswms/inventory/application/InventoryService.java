package com.tmswms.inventory.application;

import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.common.util.CodeGenerator;
import com.tmswms.common.util.SecurityUtils;
import com.tmswms.identity.application.IdentityService;
import com.tmswms.identity.domain.User;
import com.tmswms.inventory.api.InventoryDtos.*;
import com.tmswms.inventory.domain.*;
import com.tmswms.inventory.domain.InventoryEnums.*;
import com.tmswms.inventory.infrastructure.*;
import com.tmswms.warehouse.application.WarehouseService;
import com.tmswms.warehouse.domain.Warehouse;
import com.tmswms.warehouse.domain.WarehouseBin;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockBalanceRepository stockBalanceRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final InventoryMovementRepository movementRepository;
    private final WarehouseService warehouseService;
    private final IdentityService identityService;
    private final ApplicationEventPublisher events;

    public InventoryService(
            ProductRepository productRepository,
            StockBalanceRepository stockBalanceRepository,
            InventoryTransactionRepository transactionRepository,
            InventoryMovementRepository movementRepository,
            WarehouseService warehouseService,
            IdentityService identityService,
            ApplicationEventPublisher events
    ) {
        this.productRepository = productRepository;
        this.stockBalanceRepository = stockBalanceRepository;
        this.transactionRepository = transactionRepository;
        this.movementRepository = movementRepository;
        this.warehouseService = warehouseService;
        this.identityService = identityService;
        this.events = events;
    }

    // ---- Products ----
    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductResponse.from(findProductEntity(id));
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest req) {
        String sku = req.sku().trim().toUpperCase();
        if (productRepository.existsBySku(sku)) {
            throw ApiException.conflict("SKU already exists: " + sku);
        }
        String barcode = normalizeNullable(req.barcode());
        if (barcode != null && productRepository.existsByBarcode(barcode)) {
            throw ApiException.conflict("Barcode already exists: " + barcode);
        }
        String rfid = normalizeNullable(req.rfidTag());
        if (rfid != null && productRepository.existsByRfidTag(rfid)) {
            throw ApiException.conflict("RFID tag already exists: " + rfid);
        }
        Product p = new Product();
        p.setSku(sku);
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setCategory(req.category());
        p.setUnitOfMeasure(req.unitOfMeasure().trim().toUpperCase());
        p.setBarcode(barcode);
        p.setRfidTag(rfid);
        p.setWeightKg(req.weightKg() != null ? req.weightKg() : BigDecimal.ZERO);
        p.setVolumeM3(req.volumeM3() != null ? req.volumeM3() : BigDecimal.ZERO);
        p.setMinStockThreshold(req.minStockThreshold() != null ? req.minStockThreshold() : BigDecimal.ZERO);
        Product saved = productRepository.save(p);
        events.publishEvent(AuditEvent.of("inventory", "CREATE_PRODUCT", "Product",
                String.valueOf(saved.getId()), "{\"sku\":\"" + sku + "\"}"));
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, UpdateProductRequest req) {
        Product p = findProductEntity(id);
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setCategory(req.category());
        p.setUnitOfMeasure(req.unitOfMeasure().trim().toUpperCase());
        p.setBarcode(normalizeNullable(req.barcode()));
        p.setRfidTag(normalizeNullable(req.rfidTag()));
        if (req.weightKg() != null) p.setWeightKg(req.weightKg());
        if (req.volumeM3() != null) p.setVolumeM3(req.volumeM3());
        if (req.minStockThreshold() != null) p.setMinStockThreshold(req.minStockThreshold());
        p.setActive(req.active());
        return ProductResponse.from(productRepository.save(p));
    }

    // ---- Balances & Movements ----
    @Transactional(readOnly = true)
    public List<StockBalanceResponse> listBalances(Long warehouseId, Long productId, Long binId, boolean lowStockOnly) {
        return stockBalanceRepository.search(warehouseId, productId, binId).stream()
                .map(StockBalanceResponse::from)
                .filter(b -> !lowStockOnly || b.lowStock())
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> listTransactions(Long warehouseId, Pageable pageable) {
        var page = warehouseId != null
                ? transactionRepository.findByWarehouseId(warehouseId, pageable)
                : transactionRepository.findAll(pageable);
        return PageResponse.from(page.map(TransactionResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> listMovements(Long productId, Pageable pageable) {
        var page = productId != null
                ? movementRepository.findByProductId(productId, pageable)
                : movementRepository.findAll(pageable);
        return PageResponse.from(page.map(MovementResponse::from));
    }

    @Transactional
    public TransactionResponse receive(ReceiveStockRequest req) {
        String idempotencyKey = normalizeNullable(req.idempotencyKey());
        if (idempotencyKey != null) {
            Optional<InventoryMovement> existing = movementRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return TransactionResponse.from(existing.get().getTransaction());
            }
        }
        Warehouse wh = warehouseService.findWarehouseEntity(req.warehouseId());
        WarehouseBin toBin = requireBinInWarehouse(req.toBinId(), wh.getId());
        Product product = findProductEntity(req.productId());
        String lot = normalizeLot(req.lotNumber());

        StockBalance balance = lockOrCreateBalance(wh, toBin, product, lot);
        balance.increase(req.quantity());
        stockBalanceRepository.save(balance);

        InventoryTransaction tx = createTransaction(wh, TransactionType.RECEIPT, "RECEIVE",
                req.referenceCode(), req.notes());
        addMovement(tx, product, null, toBin, lot, req.quantity(), req.unitCost(), req.rfidTag(), idempotencyKey);
        InventoryTransaction saved = transactionRepository.save(tx);
        events.publishEvent(AuditEvent.of("inventory", "RECEIVE_STOCK", "InventoryTransaction",
                String.valueOf(saved.getId()), "{\"sku\":\"" + product.getSku() + "\",\"qty\":" + req.quantity() + "}"));
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse transfer(TransferStockRequest req) {
        return performBinMove(req.warehouseId(), req.fromBinId(), req.toBinId(), req.productId(),
                req.lotNumber(), req.quantity(), TransactionType.TRANSFER, "TRANSFER",
                req.referenceCode(), req.notes(), req.idempotencyKey());
    }

    @Transactional
    public TransactionResponse putaway(TransferStockRequest req) {
        return performBinMove(req.warehouseId(), req.fromBinId(), req.toBinId(), req.productId(),
                req.lotNumber(), req.quantity(), TransactionType.PUTAWAY, "PUTAWAY",
                req.referenceCode(), req.notes(), req.idempotencyKey());
    }

    // Reservation methods are internal to the inventory module. The order service
    // owns the per-line reservation and holds the order row lock.
    @Transactional
    void reserveForOrder(Long warehouseId, Long binId, Long productId, String lotNumber, BigDecimal quantity) {
        lockExistingBalance(warehouseId, binId, productId, lotNumber).reserve(quantity);
    }

    @Transactional
    void releaseForOrder(Long warehouseId, Long binId, Long productId, String lotNumber, BigDecimal quantity) {
        lockExistingBalance(warehouseId, binId, productId, lotNumber).releaseReservation(quantity);
    }

    private StockBalance lockExistingBalance(Long warehouseId, Long binId, Long productId, String lotNumber) {
        WarehouseBin bin = requireBinInWarehouse(binId, warehouseId);
        Product product = findProductEntity(productId);
        return stockBalanceRepository.findForUpdate(bin.getId(), product.getId(), normalizeLot(lotNumber))
                .orElseThrow(() -> ApiException.unprocessable("INSUFFICIENT_STOCK",
                        "No stock available for SKU " + product.getSku() + " in bin " + bin.getCode()));
    }

    @Transactional
    public TransactionResponse dispatch(DispatchStockRequest req) {
        return dispatchInternal(req, false);
    }

    @Transactional
    TransactionResponse dispatchForOrder(DispatchStockRequest req) {
        return dispatchInternal(req, true);
    }

    private TransactionResponse dispatchInternal(DispatchStockRequest req, boolean reserved) {
        String idempotencyKey = normalizeNullable(req.idempotencyKey());
        if (idempotencyKey != null) {
            Optional<InventoryMovement> existing = movementRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                if (reserved) {
                    throw ApiException.conflict("Order dispatch movement already exists");
                }
                return TransactionResponse.from(existing.get().getTransaction());
            }
        }
        Warehouse wh = warehouseService.findWarehouseEntity(req.warehouseId());
        WarehouseBin fromBin = requireBinInWarehouse(req.fromBinId(), wh.getId());
        Product product = findProductEntity(req.productId());
        String lot = normalizeLot(req.lotNumber());

        StockBalance balance = stockBalanceRepository.findForUpdate(fromBin.getId(), product.getId(), lot)
                .orElseThrow(() -> ApiException.unprocessable("INSUFFICIENT_STOCK",
                        "No stock available for SKU " + product.getSku() + " in bin " + fromBin.getCode()));
        if (reserved) {
            balance.dispatchReserved(req.quantity());
        } else {
            balance.decrease(req.quantity());
        }
        stockBalanceRepository.save(balance);

        InventoryTransaction tx = createTransaction(wh, TransactionType.DISPATCH, "DISPATCH",
                req.referenceCode(), req.notes());
        addMovement(tx, product, fromBin, null, lot, req.quantity(), null, null, idempotencyKey);
        InventoryTransaction saved = transactionRepository.save(tx);
        events.publishEvent(AuditEvent.of("inventory", "DISPATCH_STOCK", "InventoryTransaction",
                String.valueOf(saved.getId()), "{\"sku\":\"" + product.getSku() + "\",\"qty\":" + req.quantity() + "}"));
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse adjust(AdjustStockRequest req) {
        if (req.quantityDelta().compareTo(BigDecimal.ZERO) == 0) {
            throw ApiException.badRequest("quantityDelta must not be zero");
        }
        String idempotencyKey = normalizeNullable(req.idempotencyKey());
        if (idempotencyKey != null) {
            Optional<InventoryMovement> existing = movementRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return TransactionResponse.from(existing.get().getTransaction());
            }
        }
        Warehouse wh = warehouseService.findWarehouseEntity(req.warehouseId());
        WarehouseBin bin = requireBinInWarehouse(req.binId(), wh.getId());
        Product product = findProductEntity(req.productId());
        String lot = normalizeLot(req.lotNumber());

        StockBalance balance = lockOrCreateBalance(wh, bin, product, lot);
        BigDecimal absQty = req.quantityDelta().abs();
        WarehouseBin fromBin = null;
        WarehouseBin toBin = null;
        if (req.quantityDelta().compareTo(BigDecimal.ZERO) > 0) {
            balance.increase(absQty);
            toBin = bin;
        } else {
            balance.decrease(absQty);
            fromBin = bin;
        }
        stockBalanceRepository.save(balance);

        InventoryTransaction tx = createTransaction(wh, TransactionType.ADJUSTMENT, "ADJUSTMENT",
                null, req.reason());
        addMovement(tx, product, fromBin, toBin, lot, absQty, null, null, idempotencyKey);
        InventoryTransaction saved = transactionRepository.save(tx);
        events.publishEvent(AuditEvent.of("inventory", "ADJUST_STOCK", "InventoryTransaction",
                String.valueOf(saved.getId()), "{\"sku\":\"" + product.getSku() + "\",\"delta\":" + req.quantityDelta() + "}"));
        return TransactionResponse.from(saved);
    }

    private TransactionResponse performBinMove(
            Long warehouseId, Long fromBinId, Long toBinId, Long productId,
            String lotNumber, BigDecimal quantity, TransactionType txType,
            String refType, String refCode, String notes, String rawIdempotencyKey
    ) {
        if (fromBinId.equals(toBinId)) {
            throw ApiException.badRequest("Source and destination bins must differ");
        }
        String idempotencyKey = normalizeNullable(rawIdempotencyKey);
        if (idempotencyKey != null) {
            Optional<InventoryMovement> existing = movementRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return TransactionResponse.from(existing.get().getTransaction());
            }
        }
        Warehouse wh = warehouseService.findWarehouseEntity(warehouseId);
        WarehouseBin fromBin = requireBinInWarehouse(fromBinId, wh.getId());
        WarehouseBin toBin = requireBinInWarehouse(toBinId, wh.getId());
        Product product = findProductEntity(productId);
        String lot = normalizeLot(lotNumber);

        // Deterministic lock order by binId prevents deadlocks under concurrent transfers
        StockBalance fromBalance;
        StockBalance toBalance;
        if (fromBin.getId() < toBin.getId()) {
            fromBalance = stockBalanceRepository.findForUpdate(fromBin.getId(), product.getId(), lot)
                    .orElseThrow(() -> ApiException.unprocessable("INSUFFICIENT_STOCK",
                            "No stock available in source bin " + fromBin.getCode()));
            toBalance = lockOrCreateBalance(wh, toBin, product, lot);
        } else {
            toBalance = lockOrCreateBalance(wh, toBin, product, lot);
            fromBalance = stockBalanceRepository.findForUpdate(fromBin.getId(), product.getId(), lot)
                    .orElseThrow(() -> ApiException.unprocessable("INSUFFICIENT_STOCK",
                            "No stock available in source bin " + fromBin.getCode()));
        }

        fromBalance.decrease(quantity);
        toBalance.increase(quantity);
        stockBalanceRepository.save(fromBalance);
        stockBalanceRepository.save(toBalance);

        InventoryTransaction tx = createTransaction(wh, txType, refType, refCode, notes);
        addMovement(tx, product, fromBin, toBin, lot, quantity, null, null, idempotencyKey);
        InventoryTransaction saved = transactionRepository.save(tx);
        events.publishEvent(AuditEvent.of("inventory", txType.name() + "_STOCK", "InventoryTransaction",
                String.valueOf(saved.getId()), "{\"sku\":\"" + product.getSku() + "\",\"qty\":" + quantity + "}"));
        return TransactionResponse.from(saved);
    }

    private StockBalance lockOrCreateBalance(Warehouse wh, WarehouseBin bin, Product product, String lot) {
        return stockBalanceRepository.findForUpdate(bin.getId(), product.getId(), lot)
                .orElseGet(() -> {
                    StockBalance sb = new StockBalance();
                    sb.setWarehouse(wh);
                    sb.setBin(bin);
                    sb.setProduct(product);
                    sb.setLotNumber(lot);
                    sb.setQuantityOnHand(BigDecimal.ZERO);
                    sb.setQuantityReserved(BigDecimal.ZERO);
                    return stockBalanceRepository.saveAndFlush(sb);
                });
    }

    private InventoryTransaction createTransaction(
            Warehouse wh, TransactionType type, String refType, String refCode, String notes
    ) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setTransactionCode(CodeGenerator.generate("TX"));
        tx.setTransactionType(type);
        tx.setStatus(TransactionStatus.CONFIRMED);
        tx.setWarehouse(wh);
        tx.setReferenceType(refType);
        tx.setReferenceCode(refCode);
        tx.setNotes(notes);
        tx.setPerformedAt(Instant.now());
        SecurityUtils.currentUsername().ifPresent(uname -> {
            try {
                User user = identityService.findUserByUsername(uname);
                tx.setPerformedBy(user);
            } catch (Exception ignored) {
                // Non-persisted test principal
            }
        });
        return tx;
    }

    private void addMovement(
            InventoryTransaction tx, Product product, WarehouseBin fromBin, WarehouseBin toBin,
            String lot, BigDecimal qty, BigDecimal unitCost, String rfidTag, String idempotencyKey
    ) {
        InventoryMovement m = new InventoryMovement();
        m.setTransaction(tx);
        m.setProduct(product);
        m.setFromBin(fromBin);
        m.setToBin(toBin);
        m.setLotNumber(lot);
        m.setQuantity(qty);
        m.setUnitCost(unitCost);
        m.setRfidTag(normalizeNullable(rfidTag));
        m.setIdempotencyKey(idempotencyKey);
        tx.getMovements().add(m);
    }

    private WarehouseBin requireBinInWarehouse(Long binId, Long warehouseId) {
        WarehouseBin bin = warehouseService.findBinEntity(binId);
        if (!bin.getZone().getWarehouse().getId().equals(warehouseId)) {
            throw ApiException.badRequest("Bin " + bin.getCode() + " does not belong to warehouse id " + warehouseId);
        }
        return bin;
    }

    @Transactional(readOnly = true)
    public Product findProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Product> findProductByRfidTag(String rfidTag) {
        return productRepository.findByRfidTag(rfidTag);
    }

    @Transactional(readOnly = true)
    public long countProducts() {
        return productRepository.count();
    }

    @Transactional(readOnly = true)
    public long countLowStockBalances() {
        return stockBalanceRepository.search(null, null, null).stream()
                .map(StockBalanceResponse::from)
                .filter(StockBalanceResponse::lowStock)
                .count();
    }

    @Transactional(readOnly = true)
    public BigDecimal totalQuantityOnHand() {
        return stockBalanceRepository.findAll().stream()
                .map(StockBalance::getQuantityOnHand)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String normalizeLot(String lot) {
        return lot == null ? "" : lot.trim().toUpperCase();
    }

    private String normalizeNullable(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
