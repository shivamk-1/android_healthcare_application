package com.example.healthcare;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.healthcare.model.CartItem;
import com.example.healthcare.model.Medicine;
import com.example.healthcare.model.MedicineBatch;
import com.example.healthcare.model.Order;
import com.example.healthcare.model.OrderItem;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * End-to-end instrumented tests for Database operations:
 * registration, login, admin login, medicines, batches, expiry detection,
 * cart, FEFO order placement, and order status updates.
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseFlowTest {

    private Context context;
    private Database db;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase("healthcare.db");
        db = new Database(context);
    }

    @After
    public void tearDown() {
        db.close();
        context.deleteDatabase("healthcare.db");
    }

    @Test
    public void customerAndAdminAuth_worksCorrectly() {
        assertFalse(db.hasAnyAdmin());
        assertTrue(db.registerUser("alice", "alice@example.com", "Alice@123"));
        assertFalse(db.registerUser("alice", "alice2@example.com", "Alice@123")); // duplicate
        assertEquals(1, db.login("alice", "Alice@123"));
        assertEquals(0, db.login("alice", "WrongPass"));

        assertTrue(db.registerAdmin("admin1", "admin@example.com", "Admin@123"));
        assertTrue(db.hasAnyAdmin());
        assertTrue(db.loginAdmin("admin1", "Admin@123"));
        assertFalse(db.loginAdmin("alice", "Alice@123")); // customer cannot log in as admin
    }

    @Test
    public void medicineBatchesAndExpiryDetection_excludesExpiredStock() {
        Medicine med = new Medicine();
        med.setName("Test Paracetamol");
        med.setCategory("Pain & Fever");
        med.setManufacturer("TestLab");
        med.setPrice(25.0);
        med.setDescription("Fever relief");
        med.setActive(true);
        long medId = db.addMedicine(med);
        assertTrue(medId > 0);

        // Add an expired batch (should NOT count toward purchasable stock)
        MedicineBatch expiredBatch = new MedicineBatch();
        expiredBatch.setMedicineId((int) medId);
        expiredBatch.setBatchNumber("EXP01");
        expiredBatch.setMfgDate(DateUtils.getDateAfterDays(-400));
        expiredBatch.setExpiryDate(DateUtils.getDateAfterDays(-10));
        expiredBatch.setQuantity(100);
        db.addBatch(expiredBatch);

        // Add a valid batch
        MedicineBatch validBatch = new MedicineBatch();
        validBatch.setMedicineId((int) medId);
        validBatch.setBatchNumber("VAL01");
        validBatch.setMfgDate(DateUtils.getDateAfterDays(-10));
        validBatch.setExpiryDate(DateUtils.getDateAfterDays(180));
        validBatch.setQuantity(15);
        db.addBatch(validBatch);

        Medicine loaded = db.getMedicineById((int) medId);
        assertNotNull(loaded);
        assertEquals(15, loaded.getTotalAvailableQuantity());
        assertFalse(db.getExpiredBatches().isEmpty());
    }

    @Test
    public void orderPlacement_deductsFefoAndUpdatesStatus() {
        db.registerUser("bob", "bob@example.com", "Bob@1234");

        Medicine med = new Medicine();
        med.setName("FEFO Med");
        med.setCategory("General");
        med.setManufacturer("Lab");
        med.setPrice(40.0);
        med.setActive(true);
        long medId = db.addMedicine(med);

        // Earlier-expiring batch with qty 3
        MedicineBatch b1 = new MedicineBatch(0, (int) medId, "B_EARLY",
                DateUtils.getDateAfterDays(-30), DateUtils.getDateAfterDays(20), 3);
        // Later-expiring batch with qty 10
        MedicineBatch b2 = new MedicineBatch(0, (int) medId, "B_LATE",
                DateUtils.getDateAfterDays(-5), DateUtils.getDateAfterDays(300), 10);
        db.addBatch(b1);
        db.addBatch(b2);

        db.addOrIncrementMedicineCart("bob", (int) medId, "FEFO Med", 40.0, 5);
        List<CartItem> cart = db.getCartItems("bob", "medicine");
        assertEquals(1, cart.size());
        assertEquals(5, cart.get(0).getQuantity());

        Order order = new Order();
        order.setUsername("bob");
        order.setFullName("Bob Smith");
        order.setAddress("123 Main St");
        order.setContactNo("9876543210");
        order.setPincode(110001);
        order.setDate("11/12/2026");
        order.setTotalAmount(200.0);
        order.setOrderType("medicine");
        order.setStatus("Pending");

        long orderId = db.placeMedicineOrder(order, cart);
        assertTrue(orderId > 0);

        // Cart should be cleared
        assertTrue(db.getCartItems("bob", "medicine").isEmpty());

        // Remaining stock should be 13 - 5 = 8
        Medicine updatedMed = db.getMedicineById((int) medId);
        assertEquals(8, updatedMed.getTotalAvailableQuantity());

        // Order items should show 3 from B_EARLY and 2 from B_LATE
        List<OrderItem> items = db.getOrderItems((int) orderId);
        assertEquals(2, items.size());
        assertEquals("B_EARLY", items.get(0).getBatchNumber());
        assertEquals(3, items.get(0).getQuantity());
        assertEquals("B_LATE", items.get(1).getBatchNumber());
        assertEquals(2, items.get(1).getQuantity());

        // Admin status update
        db.updateOrderStatus((int) orderId, "Accepted");
        assertEquals("Accepted", db.getOrderById((int) orderId).getStatus());
        db.updateOrderStatus((int) orderId, "Delivered");
        assertEquals("Delivered", db.getOrderById((int) orderId).getStatus());
    }
}
