package com.agristock.service;

import com.agristock.model.AgriException;
import com.agristock.model.Models.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class Persistence {
    public static final Path FILE = Paths.get("data", "agristock_state.csv");

    private static String e(Object o) {
        if (o == null) return "";
        return o.toString().replace("\\", "\\\\").replace(",", "\\c").replace("\n", "\\n").replace("\r", "");
    }

    private static String u(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 'c' ? ',' : n == 'n' ? '\n' : n);
            } else sb.append(c);
        }
        return sb.toString();
    }

    private static String[] split(String line) {
        String[] raw = line.split(",", -1);
        for (int i = 0; i < raw.length; i++) raw[i] = u(raw[i]);
        return raw;
    }

    private static String col(String[] t, int idx) {
        return idx < t.length ? t[idx] : "";
    }

    private static LocalDate d(String s) { return s.isEmpty() ? null : LocalDate.parse(s); }
    private static double n(String s) { return s.isEmpty() ? 0 : Double.parseDouble(s); }

    /** Date parse that tolerates old or malformed values instead of aborting the whole load. */
    private static LocalDate dSafe(String s) {
        try { return d(s); } catch (RuntimeException ex) { return null; }
    }

    private static <T> List<T> oldestFirst(Iterable<T> list) {
        List<T> l = new ArrayList<>();
        for (T t : list) l.add(t);
        Collections.reverse(l);
        return l;
    }

    // ------------------------------------------------------------ SAVE
    public static void save(AgriStockSystem s) {
        Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                line(w, "COUNTER", s.saleCounter, s.deliveryCounter, s.spoilageCounter, s.itemCounter);
                line(w, "SETTING", s.lowStockKg, s.agingDays, s.nearExpiryDays);
                s.users.inOrder(x -> line(w, "USER", x.username, x.passwordHash, x.fullName, x.role.name(), x.active));
                for (Farm x : oldestFirst(s.farms)) line(w, "FARM", x.id, x.name, x.location, x.size);
                for (Crop x : oldestFirst(s.crops)) line(w, "CROP", x.name, x.variety, x.category);
                for (Farmer f : oldestFirst(s.farmers)) {
                    line(w, "FARMER", f.id, f.name, f.contact);
                    for (HarvestLog h : oldestFirst(f.harvests)) line(w, "HLOG", f.id, h.cropType, h.quantity, h.date);
                }
                s.batches.inOrder(b -> line(w, "BATCH", b.batchId, b.farmId, b.plot, b.crop, b.variety, b.worker, b.farmerId,
                        b.unit, b.originalQty, b.quantityKg, b.harvestDate, b.expiryDate, b.status.name(), b.grade));
                for (StockRecord r : oldestFirst(s.stockRecords))
                    line(w, "SREC", r.batchId, r.harvestedQty, r.rejectedQty, r.saleableQty, r.grade, r.ripeness, r.rejectReason, r.recorded);
                for (Batch b : s.inspectionQueue) line(w, "INSPQ", b.batchId);
                for (StorageEntry x : s.rotationQueue) line(w, "STORE", x.batchId, x.location, x.qty, x.storageDate, x.conditions, x.rotations);
                s.stock.inOrder(x -> line(w, "STOCK", x.itemId, x.crop, x.category, x.harvestDate, x.expiryDate, x.grade, x.location,
                        x.harvested, x.stored, x.reserved, x.sold, x.dispatched, x.damaged, x.remaining, x.unitValue));
                for (Sale x : oldestFirst(s.sales)) line(w, "SALE", x.ref, x.buyer, x.itemId, x.crop, x.qty, x.unitPrice, x.date, x.status, x.deliveryScheduled);
                for (Delivery x : oldestFirst(s.deliveries)) line(w, "DELIV", x.id, x.saleRef, x.company, x.itemId, x.qty, x.dispatchedQty,
                        x.receivedQty, x.deadline, x.dispatchDate, x.receivedDate, x.urgency, x.vehicle, x.destination, x.status);
                for (Spoilage x : oldestFirst(s.spoilage)) line(w, "SPOIL", x.id, x.itemId, x.qty, x.reason, x.reporter, x.approver, x.lossValue, x.date, x.status, x.kind);
                for (YieldRecord y : s.yields) line(w, "YIELD", y.crop, y.season, y.yield, y.demand);
                for (AuditEntry a : oldestFirst(s.audit)) line(w, "AUDIT", a.type, a.ref, a.user, a.note, a.recorded, a.physical, a.discrepancy, a.time);
            }
            try {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | UncheckedIOException ex) {
            try { Files.deleteIfExists(tmp); } catch (IOException ignored) {}
            throw new AgriException("Could not save system state: " + ex.getMessage());
        }
    }

    private static void line(Writer w, String type, Object... f) {
        try {
            StringBuilder sb = new StringBuilder(type);
            for (Object o : f) sb.append(',').append(e(o));
            w.write(sb.append('\n').toString());
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    // ------------------------------------------------------------ LOAD
    /** @return true if a saved state was found and loaded. */
    public static boolean load(AgriStockSystem s) {
        if (!Files.exists(FILE)) return false;
        try (BufferedReader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            String ln;
            while ((ln = r.readLine()) != null) {
                if (ln.isBlank()) continue;
                String[] t = split(ln);
                switch (t[0]) {
                    case "COUNTER":
                        s.saleCounter = (int) n(col(t, 1));
                        s.deliveryCounter = (int) n(col(t, 2));
                        s.spoilageCounter = (int) n(col(t, 3));
                        s.itemCounter = (int) n(col(t, 4));
                        break;
                    case "SETTING": s.lowStockKg = n(col(t,1)); s.agingDays = (int) n(col(t,2)); s.nearExpiryDays = (int) n(col(t,3)); break;
                    case "USER": { User x = new User(col(t,1), col(t,2), col(t,3), Role.valueOf(col(t,4))); x.active = Boolean.parseBoolean(col(t,5)); s.users.insert(x.username, x); break; }
                    case "FARM": {
                        // Older files omitted the size column; default it to 1 hectare.
                        String size = col(t,4);
                        s.farms.addFirst(new Farm(col(t,1), col(t,2), col(t,3), size.isEmpty() ? 1.0 : n(size))); break;
                    }
                    case "CROP": s.crops.addFirst(new Crop(col(t,1), col(t,2), col(t,3))); break;
                    case "FARMER": s.farmers.addFirst(new Farmer(col(t,1), col(t,2), col(t,3))); break;
                    case "HLOG": { Farmer f = s.findFarmer(col(t,1)); if (f != null) f.harvests.addFirst(new HarvestLog(col(t,2), n(col(t,3)), dSafe(col(t,4)))); break; }
                    case "BATCH": {
                        Batch b = new Batch();
                        b.batchId = col(t,1); b.farmId = col(t,2); b.plot = col(t,3); b.crop = col(t,4); b.variety = col(t,5); b.worker = col(t,6); b.farmerId = col(t,7);
                        b.unit = col(t,8); b.originalQty = n(col(t,9)); b.quantityKg = n(col(t,10)); b.harvestDate = dSafe(col(t,11)); b.expiryDate = dSafe(col(t,12));
                        b.status = BatchStatus.valueOf(col(t,13)); b.grade = col(t,14);
                        s.batches.insert(b.batchId, b); break;
                    }
                    case "SREC": {
                        StockRecord x = new StockRecord();
                        x.batchId = col(t,1); x.harvestedQty = n(col(t,2)); x.rejectedQty = n(col(t,3)); x.saleableQty = n(col(t,4)); x.grade = col(t,5);
                        x.ripeness = col(t,6); x.rejectReason = col(t,7);
                        // Older files had a moisture % column between rejectReason and recorded.
                        x.recorded = dSafe(col(t,8));
                        if (x.recorded == null) x.recorded = dSafe(col(t,9));
                        s.stockRecords.addFirst(x); break;
                    }
                    case "INSPQ": { Batch b = s.batches.search(col(t,1)); if (b != null) s.inspectionQueue.enqueue(b); break; }
                    case "STORE": {
                        StorageEntry x = new StorageEntry();
                        x.batchId = col(t,1); x.location = col(t,2); x.qty = n(col(t,3)); x.storageDate = dSafe(col(t,4)); x.conditions = col(t,5); x.rotations = (int) n(col(t,6));
                        s.rotationQueue.enqueue(x); break;
                    }
                    case "STOCK": {
                        StockItem x = new StockItem();
                        x.itemId = col(t,1); x.crop = col(t,2); x.category = col(t,3); x.harvestDate = dSafe(col(t,4)); x.expiryDate = dSafe(col(t,5)); x.grade = col(t,6); x.location = col(t,7);
                        x.harvested = n(col(t,8)); x.stored = n(col(t,9)); x.reserved = n(col(t,10)); x.sold = n(col(t,11)); x.dispatched = n(col(t,12));
                        x.damaged = n(col(t,13)); x.remaining = n(col(t,14)); x.unitValue = n(col(t,15));
                        s.stock.insert(x.itemId, x); break;
                    }
                    case "SALE": {
                        Sale x = new Sale();
                        x.ref = col(t,1); x.buyer = col(t,2); x.itemId = col(t,3); x.crop = col(t,4); x.qty = n(col(t,5)); x.unitPrice = n(col(t,6)); x.date = dSafe(col(t,7));
                        x.status = col(t,8); x.deliveryScheduled = Boolean.parseBoolean(col(t,9));
                        s.sales.addFirst(x);
                        if (x.status.equals("PENDING")) s.pendingSales.enqueue(x);
                        break;
                    }
                    case "DELIV": {
                        Delivery x = new Delivery();
                        x.id = col(t,1); x.saleRef = col(t,2); x.company = col(t,3); x.itemId = col(t,4); x.qty = n(col(t,5)); x.dispatchedQty = n(col(t,6)); x.receivedQty = n(col(t,7));
                        x.deadline = dSafe(col(t,8)); x.dispatchDate = dSafe(col(t,9)); x.receivedDate = dSafe(col(t,10)); x.urgency = (int) n(col(t,11));
                        x.vehicle = col(t,12); x.destination = col(t,13); x.status = col(t,14);
                        s.deliveries.addFirst(x);
                        if (x.status.equals("SCHEDULED")) s.deliveryQueue.enqueue(x);
                        break;
                    }
                    case "SPOIL": {
                        Spoilage x = new Spoilage();
                        x.id = col(t,1); x.itemId = col(t,2); x.qty = n(col(t,3)); x.reason = col(t,4); x.reporter = col(t,5); x.approver = col(t,6);
                        x.lossValue = n(col(t,7)); x.date = dSafe(col(t,8)); x.status = col(t,9); x.kind = col(t,10);
                        s.spoilage.addFirst(x); break;
                    }
                    case "YIELD": s.yields.add(new YieldRecord(col(t,1), col(t,2), n(col(t,3)), n(col(t,4)))); break;
                    case "AUDIT": {
                        AuditEntry a = new AuditEntry();
                        a.type = col(t,1); a.ref = col(t,2); a.user = col(t,3); a.note = col(t,4); a.recorded = n(col(t,5)); a.physical = n(col(t,6));
                        a.discrepancy = n(col(t,7));
                        try { a.time = LocalDateTime.parse(col(t,8)); } catch (RuntimeException ex) { a.time = LocalDateTime.now(); }
                        s.audit.addFirst(a); break;
                    }
                    default: break;
                }
            }
            s.rebuildExpiryHeap();
            return true;
        } catch (IOException | RuntimeException ex) {
            throw new AgriException("Saved data could not be read (" + ex.getMessage() + "). Rename or delete data/agristock_state.csv to start fresh.");
        }
    }
}
