package com.example.healthcare;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.example.healthcare.model.CartItem;
import com.example.healthcare.model.CustomerProfile;
import com.example.healthcare.model.Medicine;
import com.example.healthcare.model.MedicineBatch;
import com.example.healthcare.model.Order;
import com.example.healthcare.model.OrderItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite database helper for HealthBridge.
 * Preserves existing tables (users, cart, orderplace) and adds
 * medicines, medicine_batches, orders, and order_items tables.
 */
public class Database extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "healthcare.db";
    private static final int DATABASE_VERSION = 3;

    public Database(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Users table (includes profile & delivery address columns)
        String createUsers = "CREATE TABLE IF NOT EXISTS users ("
                + "username TEXT PRIMARY KEY, "
                + "email TEXT, "
                + "password TEXT, "
                + "phone TEXT, "
                + "full_name TEXT, "
                + "address TEXT, "
                + "pincode TEXT, "
                + "role TEXT DEFAULT 'customer')";
        db.execSQL(createUsers);

        // 2. Cart table (keeps original columns + medicine_id and quantity)
        String createCart = "CREATE TABLE IF NOT EXISTS cart ("
                + "cart_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT, "
                + "product TEXT, "
                + "price REAL, "
                + "otype TEXT, "
                + "medicine_id INTEGER DEFAULT 0, "
                + "quantity INTEGER DEFAULT 1)";
        db.execSQL(createCart);

        // 3. Legacy orderplace table (kept for Lab Tests & Doctor Appointments)
        String createOrderPlace = "CREATE TABLE IF NOT EXISTS orderplace ("
                + "username TEXT, "
                + "fullname TEXT, "
                + "address TEXT, "
                + "contactno TEXT, "
                + "pincode INTEGER, "
                + "date TEXT, "
                + "time TEXT, "
                + "amount REAL, "
                + "otype TEXT)";
        db.execSQL(createOrderPlace);

        // 4. New pharmacy tables (medicines, batches, orders, order_items)
        createPharmacyTables(db);

        // 5. Seed initial medicines and batches so the catalog works out of the box
        seedInitialMedicinesIfEmpty(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            addColumnIfMissing(db, "users", "phone", "TEXT");
        }
        if (oldVersion < 3) {
            addColumnIfMissing(db, "users", "full_name", "TEXT");
            addColumnIfMissing(db, "users", "address", "TEXT");
            addColumnIfMissing(db, "users", "pincode", "TEXT");
            addColumnIfMissing(db, "users", "role", "TEXT DEFAULT 'customer'");

            addColumnIfMissing(db, "cart", "cart_id", "INTEGER");
            addColumnIfMissing(db, "cart", "medicine_id", "INTEGER DEFAULT 0");
            addColumnIfMissing(db, "cart", "quantity", "INTEGER DEFAULT 1");

            createPharmacyTables(db);
            seedInitialMedicinesIfEmpty(db);
        }
    }

    private void createPharmacyTables(SQLiteDatabase db) {
        String createMedicines = "CREATE TABLE IF NOT EXISTS medicines ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "description TEXT, "
                + "category TEXT, "
                + "manufacturer TEXT, "
                + "price REAL NOT NULL, "
                + "image_name TEXT, "
                + "is_active INTEGER DEFAULT 1)";
        db.execSQL(createMedicines);

        String createBatches = "CREATE TABLE IF NOT EXISTS medicine_batches ("
                + "batch_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "medicine_id INTEGER NOT NULL, "
                + "batch_number TEXT NOT NULL, "
                + "mfg_date TEXT NOT NULL, "
                + "expiry_date TEXT NOT NULL, "
                + "quantity INTEGER NOT NULL)";
        db.execSQL(createBatches);

        String createOrders = "CREATE TABLE IF NOT EXISTS orders ("
                + "order_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL, "
                + "fullname TEXT NOT NULL, "
                + "address TEXT NOT NULL, "
                + "contactno TEXT NOT NULL, "
                + "pincode INTEGER, "
                + "date TEXT, "
                + "time TEXT, "
                + "amount REAL NOT NULL, "
                + "otype TEXT NOT NULL, "
                + "status TEXT DEFAULT 'Pending', "
                + "prescription_uri TEXT, "
                + "created_at TEXT)";
        db.execSQL(createOrders);

        String createOrderItems = "CREATE TABLE IF NOT EXISTS order_items ("
                + "item_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "order_id INTEGER NOT NULL, "
                + "medicine_id INTEGER NOT NULL, "
                + "medicine_name TEXT NOT NULL, "
                + "batch_number TEXT, "
                + "quantity INTEGER NOT NULL, "
                + "unit_price REAL NOT NULL)";
        db.execSQL(createOrderItems);
    }

    /**
     * Safely adds a column to an existing table if it does not already exist.
     */
    private void addColumnIfMissing(SQLiteDatabase db, String tableName, String columnName, String columnDef) {
        Cursor c = null;
        try {
            c = db.rawQuery("PRAGMA table_info(" + tableName + ")", null);
            boolean exists = false;
            if (c != null) {
                int nameIndex = c.getColumnIndex("name");
                while (c.moveToNext()) {
                    if (nameIndex >= 0 && columnName.equalsIgnoreCase(c.getString(nameIndex))) {
                        exists = true;
                        break;
                    }
                }
            }
            if (!exists) {
                db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDef);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    /**
     * Seeds the 9 default medicines from the original app along with sample batches
     * (including one low-stock batch and one near-expiry batch for testing alerts).
     */
    private void seedInitialMedicinesIfEmpty(SQLiteDatabase db) {
        Cursor c = null;
        int count = 0;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM medicines", null);
            if (c.moveToFirst()) {
                count = c.getInt(0);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }

        if (count > 0) {
            return;
        }

        String[][] initialMedicines = {
                {"Uprise-D3 1000IU Capsule", "Building and keeping the bones & teeth strong. Reducing fatigue/stress and muscular pains. Boosting immunity.", "Vitamins & Supplements", "Alkem Laboratories", "50"},
                {"HealthVit Chromium Picolinate 200mcg Capsule", "Chromium is an essential trace mineral that plays an important role in helping insulin regulate blood sugar.", "Vitamins & Supplements", "HealthVit", "305"},
                {"Vitamin B Complex Capsules", "Provides relief from vitamin B deficiencies. Helps in formation of red blood cells and maintains healthy nervous system.", "Vitamins & Supplements", "Pfizer", "448"},
                {"Inlife Vitamin E Wheat Germ Oil Capsule", "Promotes health as well as skin benefit. Helps reduce skin blemish and pigmentation.", "Skin & Wellness", "Inlife Healthcare", "539"},
                {"Dolo 650 Tablet", "Helps relieve pain and fever by blocking the release of certain chemical messengers.", "Pain & Fever", "Micro Labs", "30"},
                {"Crocin 650 Advance Tablet", "Helps relieve fever and bring down a high temperature quickly.", "Pain & Fever", "GSK", "50"},
                {"Strepsils Medicated Lozenges for Sore Throat", "Relieves the symptoms of a bacterial throat infection and soothes the recovery process.", "Cold & Throat", "Reckitt", "40"},
                {"Tata 1mg Calcium + Vitamin D3", "Reduces the risk of calcium deficiency, Rickets, and Osteoporosis. Promotes joint mobility.", "Bone & Joint", "Tata 1mg", "30"},
                {"Feronia -XT Tablet", "Helps to reduce iron deficiency due to chronic blood loss or low intake of iron.", "Iron & Blood", "Emcure", "130"}
        };

        String today = DateUtils.getTodayDateString();
        String mfgRecent = DateUtils.getDateAfterDays(-60);
        String expNormal = DateUtils.getDateAfterDays(365);
        String expLater = DateUtils.getDateAfterDays(540);
        String expNear = DateUtils.getDateAfterDays(15); // Near expiry (within 30 days)

        for (int i = 0; i < initialMedicines.length; i++) {
            ContentValues medCv = new ContentValues();
            medCv.put("name", initialMedicines[i][0]);
            medCv.put("description", initialMedicines[i][1]);
            medCv.put("category", initialMedicines[i][2]);
            medCv.put("manufacturer", initialMedicines[i][3]);
            medCv.put("price", Double.parseDouble(initialMedicines[i][4]));
            medCv.put("image_name", "medicine_default");
            medCv.put("is_active", 1);

            long medId = db.insert("medicines", null, medCv);

            // Insert primary batch for each medicine
            ContentValues batchCv = new ContentValues();
            batchCv.put("medicine_id", medId);
            batchCv.put("batch_number", "B" + (100 + i));
            batchCv.put("mfg_date", mfgRecent);
            // Make Dolo 650 (index 4) have a near-expiry batch and Crocin (index 5) low stock
            if (i == 4) {
                batchCv.put("expiry_date", expNear);
                batchCv.put("quantity", 20);
            } else if (i == 5) {
                batchCv.put("expiry_date", expNormal);
                batchCv.put("quantity", 5); // Low stock (<= 10)
            } else {
                batchCv.put("expiry_date", expNormal);
                batchCv.put("quantity", 40);
            }
            db.insert("medicine_batches", null, batchCv);

            // Add a second batch for Dolo 650 so multiple-batch FEFO can be demonstrated
            if (i == 4) {
                ContentValues secondBatch = new ContentValues();
                secondBatch.put("medicine_id", medId);
                secondBatch.put("batch_number", "B" + (200 + i));
                secondBatch.put("mfg_date", today);
                secondBatch.put("expiry_date", expLater);
                secondBatch.put("quantity", 50);
                db.insert("medicine_batches", null, secondBatch);
            }
        }
    }

    // =========================================================================
    // EXISTING METHODS (Preserved for 100% backward compatibility)
    // =========================================================================

    public void addCart(String username, String product, float price, String otype) {
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("product", product);
        cv.put("price", price);
        cv.put("otype", otype);
        cv.put("medicine_id", 0);
        cv.put("quantity", 1);

        SQLiteDatabase db = getWritableDatabase();
        db.insert("cart", null, cv);
        db.close();
    }

    public int checkCart(String username, String product) {
        int result = 0;
        String[] str = {username, product};
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM cart WHERE username = ? AND product = ?", str);
            if (c.moveToFirst()) {
                result = 1;
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return result;
    }

    public void removeCart(String username, String otype) {
        String[] str = new String[]{username, otype};
        SQLiteDatabase db = getWritableDatabase();
        db.delete("cart", "username = ? and otype = ?", str);
        db.close();
    }

    public void addOrder(String username, String fullname, String address, String contact,
                         int pincode, String date, String time, float price, String otype) {
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("fullname", fullname);
        cv.put("address", address);
        cv.put("contactno", contact);
        cv.put("pincode", pincode);
        cv.put("date", date);
        cv.put("time", time);
        cv.put("amount", price);
        cv.put("otype", otype);
        SQLiteDatabase db = getWritableDatabase();
        db.insert("orderplace", null, cv);
        db.close();
    }

    public ArrayList<String> getCartData(String username, String otype) {
        ArrayList<String> arr = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String[] str = new String[]{username, otype};
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT product, price FROM cart WHERE username = ? AND otype = ?", str);
            if (c.moveToFirst()) {
                do {
                    String product = c.getString(0);
                    String price = c.getString(1);
                    arr.add(product + "$" + price);
                } while (c.moveToNext());
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return arr;
    }

    public ArrayList<String> getOrderData(String username) {
        ArrayList<String> arr = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String[] str = new String[]{username};
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM orderplace WHERE username = ?", str);
            if (c.moveToFirst()) {
                do {
                    arr.add(c.getString(1) + "$" + c.getString(2) + "$" + c.getString(3) + "$" + c.getString(4)
                            + "$" + c.getString(5) + "$" + c.getString(6) + "$" + c.getString(7) + "$" + c.getString(8) + "$");
                } while (c.moveToNext());
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return arr;
    }

    public void register(String username, String email, String password) {
        registerUser(username, email, password);
    }

    public boolean registerUser(String username, String email, String password) {
        if (isUsernameTaken(username)) {
            return false;
        }
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("email", email);
        cv.put("password", password);
        cv.put("role", "customer");

        SQLiteDatabase db = null;
        try {
            db = getWritableDatabase();
            long rowId = db.insert("users", null, cv);
            return rowId != -1;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    public boolean isUsernameTaken(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT username FROM users WHERE username = ?", new String[]{username});
            return c.moveToFirst();
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
    }

    public int login(String username, String password) {
        int result = 0;
        String[] str = new String[]{username, password};
        SQLiteDatabase db = null;
        Cursor c = null;
        try {
            db = getReadableDatabase();
            c = db.rawQuery("SELECT * FROM users WHERE username=? AND password=?", str);
            if (c.moveToFirst()) {
                result = 1;
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (c != null) {
                c.close();
            }
            if (db != null) {
                db.close();
            }
        }
        return result;
    }

    public int checkAppointmentExists(String username, String fullname, String address,
                                      String contact, String date, String time) {
        int result = 0;
        String[] str = new String[]{username, fullname, address, contact, date, time};
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM orderplace WHERE username = ? AND fullname=? AND address = ? AND contactno = ? AND date = ? AND time = ?", str);
            if (c.moveToFirst()) {
                result = 1;
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return result;
    }

    // =========================================================================
    // MEDICINE & BATCH MANAGEMENT (Phase 3)
    // =========================================================================

    public long addMedicine(Medicine med) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", med.getName());
        cv.put("description", med.getDescription());
        cv.put("category", med.getCategory());
        cv.put("manufacturer", med.getManufacturer());
        cv.put("price", med.getPrice());
        cv.put("image_name", med.getImageName() != null ? med.getImageName() : "medicine_default");
        cv.put("is_active", med.isActive() ? 1 : 0);
        long id = db.insert("medicines", null, cv);
        db.close();
        return id;
    }

    public void updateMedicine(Medicine med) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", med.getName());
        cv.put("description", med.getDescription());
        cv.put("category", med.getCategory());
        cv.put("manufacturer", med.getManufacturer());
        cv.put("price", med.getPrice());
        cv.put("image_name", med.getImageName() != null ? med.getImageName() : "medicine_default");
        cv.put("is_active", med.isActive() ? 1 : 0);
        db.update("medicines", cv, "id = ?", new String[]{String.valueOf(med.getId())});
        db.close();
    }

    public void setMedicineActive(int medicineId, boolean isActive) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_active", isActive ? 1 : 0);
        db.update("medicines", cv, "id = ?", new String[]{String.valueOf(medicineId)});
        db.close();
    }

    /**
     * Returns all medicines. Each medicine includes its total non-expired quantity
     * and nearest non-expired expiry date.
     */
    public List<Medicine> getAllMedicines(boolean includeInactive) {
        List<Medicine> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String today = DateUtils.getTodayDateString();
        String query = includeInactive
                ? "SELECT * FROM medicines ORDER BY name ASC"
                : "SELECT * FROM medicines WHERE is_active = 1 ORDER BY name ASC";
        Cursor c = null;
        try {
            c = db.rawQuery(query, null);
            while (c.moveToNext()) {
                Medicine med = readMedicineFromCursor(c);
                populateMedicineStockAndExpiry(db, med, today);
                list.add(med);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return list;
    }

    public Medicine getMedicineById(int medicineId) {
        SQLiteDatabase db = getReadableDatabase();
        String today = DateUtils.getTodayDateString();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM medicines WHERE id = ?", new String[]{String.valueOf(medicineId)});
            if (c.moveToFirst()) {
                Medicine med = readMedicineFromCursor(c);
                populateMedicineStockAndExpiry(db, med, today);
                return med;
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return null;
    }

    private Medicine readMedicineFromCursor(Cursor c) {
        Medicine med = new Medicine();
        med.setId(c.getInt(c.getColumnIndexOrThrow("id")));
        med.setName(c.getString(c.getColumnIndexOrThrow("name")));
        med.setDescription(c.getString(c.getColumnIndexOrThrow("description")));
        med.setCategory(c.getString(c.getColumnIndexOrThrow("category")));
        med.setManufacturer(c.getString(c.getColumnIndexOrThrow("manufacturer")));
        med.setPrice(c.getDouble(c.getColumnIndexOrThrow("price")));
        med.setImageName(c.getString(c.getColumnIndexOrThrow("image_name")));
        med.setActive(c.getInt(c.getColumnIndexOrThrow("is_active")) == 1);
        return med;
    }

    private void populateMedicineStockAndExpiry(SQLiteDatabase db, Medicine med, String today) {
        Cursor bc = null;
        try {
            bc = db.rawQuery(
                    "SELECT SUM(quantity), MIN(expiry_date) FROM medicine_batches "
                            + "WHERE medicine_id = ? AND quantity > 0 AND expiry_date >= ?",
                    new String[]{String.valueOf(med.getId()), today});
            if (bc.moveToFirst()) {
                med.setTotalAvailableQuantity(bc.getInt(0));
                med.setNearestExpiryDate(bc.getString(1));
            }
        } finally {
            if (bc != null) {
                bc.close();
            }
        }
    }

    public List<String> getAllCategories() {
        List<String> categories = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT DISTINCT category FROM medicines WHERE category IS NOT NULL AND category != '' ORDER BY category ASC", null);
            while (c.moveToNext()) {
                categories.add(c.getString(0));
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return categories;
    }

    public long addBatch(MedicineBatch batch) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("medicine_id", batch.getMedicineId());
        cv.put("batch_number", batch.getBatchNumber());
        cv.put("mfg_date", batch.getMfgDate());
        cv.put("expiry_date", batch.getExpiryDate());
        cv.put("quantity", batch.getQuantity());
        long id = db.insert("medicine_batches", null, cv);
        db.close();
        return id;
    }

    public void updateBatch(MedicineBatch batch) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("batch_number", batch.getBatchNumber());
        cv.put("mfg_date", batch.getMfgDate());
        cv.put("expiry_date", batch.getExpiryDate());
        cv.put("quantity", batch.getQuantity());
        db.update("medicine_batches", cv, "batch_id = ?", new String[]{String.valueOf(batch.getBatchId())});
        db.close();
    }

    public void deleteBatch(int batchId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("medicine_batches", "batch_id = ?", new String[]{String.valueOf(batchId)});
        db.close();
    }

    public List<MedicineBatch> getBatchesForMedicine(int medicineId) {
        List<MedicineBatch> batches = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM medicine_batches WHERE medicine_id = ? ORDER BY expiry_date ASC",
                    new String[]{String.valueOf(medicineId)});
            while (c.moveToNext()) {
                batches.add(readBatchFromCursor(c));
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return batches;
    }

    private MedicineBatch readBatchFromCursor(Cursor c) {
        MedicineBatch b = new MedicineBatch();
        b.setBatchId(c.getInt(c.getColumnIndexOrThrow("batch_id")));
        b.setMedicineId(c.getInt(c.getColumnIndexOrThrow("medicine_id")));
        b.setBatchNumber(c.getString(c.getColumnIndexOrThrow("batch_number")));
        b.setMfgDate(c.getString(c.getColumnIndexOrThrow("mfg_date")));
        b.setExpiryDate(c.getString(c.getColumnIndexOrThrow("expiry_date")));
        b.setQuantity(c.getInt(c.getColumnIndexOrThrow("quantity")));
        return b;
    }

    public List<Medicine> getLowStockMedicines(int threshold) {
        List<Medicine> all = getAllMedicines(false);
        List<Medicine> lowStock = new ArrayList<>();
        for (Medicine m : all) {
            if (DateUtils.isLowStock(m.getTotalAvailableQuantity(), threshold)) {
                lowStock.add(m);
            }
        }
        return lowStock;
    }

    public List<MedicineBatch> getNearExpiryBatches(int daysThreshold) {
        List<MedicineBatch> result = new ArrayList<>();
        String today = DateUtils.getTodayDateString();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM medicine_batches WHERE quantity > 0 ORDER BY expiry_date ASC", null);
            while (c.moveToNext()) {
                MedicineBatch b = readBatchFromCursor(c);
                if (DateUtils.isNearExpiry(b.getExpiryDate(), today, daysThreshold)) {
                    result.add(b);
                }
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return result;
    }

    public List<MedicineBatch> getExpiredBatches() {
        List<MedicineBatch> result = new ArrayList<>();
        String today = DateUtils.getTodayDateString();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM medicine_batches WHERE quantity > 0 AND expiry_date < ? ORDER BY expiry_date ASC",
                    new String[]{today});
            while (c.moveToNext()) {
                result.add(readBatchFromCursor(c));
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return result;
    }

    // =========================================================================
    // UPGRADED CART & ORDER OPERATIONS
    // =========================================================================

    public void addOrIncrementMedicineCart(String username, int medicineId, String name, double price, int quantityToAdd) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT cart_id, quantity FROM cart WHERE username = ? AND medicine_id = ? AND otype = 'medicine'",
                    new String[]{username, String.valueOf(medicineId)});
            if (c.moveToFirst()) {
                int cartId = c.getInt(0);
                int currentQty = c.getInt(1);
                ContentValues cv = new ContentValues();
                cv.put("quantity", currentQty + quantityToAdd);
                db.update("cart", cv, "cart_id = ?", new String[]{String.valueOf(cartId)});
            } else {
                ContentValues cv = new ContentValues();
                cv.put("username", username);
                cv.put("medicine_id", medicineId);
                cv.put("product", name);
                cv.put("price", price);
                cv.put("quantity", quantityToAdd);
                cv.put("otype", "medicine");
                db.insert("cart", null, cv);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
    }

    public void updateCartQuantity(int cartId, int newQuantity) {
        SQLiteDatabase db = getWritableDatabase();
        if (newQuantity <= 0) {
            db.delete("cart", "cart_id = ?", new String[]{String.valueOf(cartId)});
        } else {
            ContentValues cv = new ContentValues();
            cv.put("quantity", newQuantity);
            db.update("cart", cv, "cart_id = ?", new String[]{String.valueOf(cartId)});
        }
        db.close();
    }

    public void removeCartItem(int cartId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("cart", "cart_id = ?", new String[]{String.valueOf(cartId)});
        db.close();
    }

    public List<CartItem> getCartItems(String username, String otype) {
        List<CartItem> items = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT cart_id, username, medicine_id, product, price, quantity, otype FROM cart WHERE username = ? AND otype = ?",
                    new String[]{username, otype});
            while (c.moveToNext()) {
                CartItem item = new CartItem();
                item.setCartId(c.getInt(0));
                item.setUsername(c.getString(1));
                item.setMedicineId(c.getInt(2));
                item.setProductName(c.getString(3));
                item.setUnitPrice(c.getDouble(4));
                item.setQuantity(c.getInt(5) > 0 ? c.getInt(5) : 1);
                item.setOrderType(c.getString(6));
                items.add(item);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return items;
    }

    /**
     * Places a medicine order inside a transaction:
     * 1. Verifies non-expired stock is available for every item.
     * 2. Deducts stock from batches using FEFO (earliest expiry date first).
     * 3. Saves the order and order_items.
     * 4. Clears the user's medicine cart.
     * Returns the new orderId, or -1 if stock is insufficient.
     */
    public long placeMedicineOrder(Order order, List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return -1;
        }
        String today = DateUtils.getTodayDateString();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Step 1: Verify available non-expired stock for each item
            for (CartItem item : items) {
                Cursor stockCursor = db.rawQuery(
                        "SELECT SUM(quantity) FROM medicine_batches WHERE medicine_id = ? AND quantity > 0 AND expiry_date >= ?",
                        new String[]{String.valueOf(item.getMedicineId()), today});
                int available = 0;
                if (stockCursor.moveToFirst()) {
                    available = stockCursor.getInt(0);
                }
                stockCursor.close();
                if (available < item.getQuantity()) {
                    return -1;
                }
            }

            // Step 2: Insert the order header
            ContentValues orderCv = new ContentValues();
            orderCv.put("username", order.getUsername());
            orderCv.put("fullname", order.getFullName());
            orderCv.put("address", order.getAddress());
            orderCv.put("contactno", order.getContactNo());
            orderCv.put("pincode", order.getPincode());
            orderCv.put("date", order.getDate());
            orderCv.put("time", order.getTime());
            orderCv.put("amount", order.getTotalAmount());
            orderCv.put("otype", order.getOrderType() != null ? order.getOrderType() : "medicine");
            orderCv.put("status", order.getStatus() != null ? order.getStatus() : "Pending");
            orderCv.put("prescription_uri", order.getPrescriptionUri());
            orderCv.put("created_at", today);
            long orderId = db.insert("orders", null, orderCv);

            // Step 3: Deduct stock batch-by-batch (FEFO) and record order_items
            for (CartItem item : items) {
                int remainingToDeduct = item.getQuantity();
                Cursor batchCursor = db.rawQuery(
                        "SELECT batch_id, batch_number, quantity FROM medicine_batches "
                                + "WHERE medicine_id = ? AND quantity > 0 AND expiry_date >= ? "
                                + "ORDER BY expiry_date ASC",
                        new String[]{String.valueOf(item.getMedicineId()), today});

                while (batchCursor.moveToNext() && remainingToDeduct > 0) {
                    int batchId = batchCursor.getInt(0);
                    String batchNumber = batchCursor.getString(1);
                    int batchQty = batchCursor.getInt(2);

                    int take = Math.min(remainingToDeduct, batchQty);
                    ContentValues batchUpdate = new ContentValues();
                    batchUpdate.put("quantity", batchQty - take);
                    db.update("medicine_batches", batchUpdate, "batch_id = ?", new String[]{String.valueOf(batchId)});

                    ContentValues itemCv = new ContentValues();
                    itemCv.put("order_id", orderId);
                    itemCv.put("medicine_id", item.getMedicineId());
                    itemCv.put("medicine_name", item.getProductName());
                    itemCv.put("batch_number", batchNumber);
                    itemCv.put("quantity", take);
                    itemCv.put("unit_price", item.getUnitPrice());
                    db.insert("order_items", null, itemCv);

                    remainingToDeduct -= take;
                }
                batchCursor.close();
            }

            // Step 4: Clear medicine cart
            db.delete("cart", "username = ? AND otype = 'medicine'", new String[]{order.getUsername()});

            db.setTransactionSuccessful();
            return orderId;
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    public List<Order> getOrdersByUsername(String username) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM orders WHERE username = ? ORDER BY order_id DESC",
                    new String[]{username});
            while (c.moveToNext()) {
                list.add(readOrderFromCursor(c));
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return list;
    }

    public List<Order> getAllOrders() {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM orders ORDER BY order_id DESC", null);
            while (c.moveToNext()) {
                list.add(readOrderFromCursor(c));
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return list;
    }

    public Order getOrderById(int orderId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM orders WHERE order_id = ?", new String[]{String.valueOf(orderId)});
            if (c.moveToFirst()) {
                return readOrderFromCursor(c);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return null;
    }

    public List<OrderItem> getOrderItems(int orderId) {
        List<OrderItem> items = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM order_items WHERE order_id = ?", new String[]{String.valueOf(orderId)});
            while (c.moveToNext()) {
                OrderItem item = new OrderItem();
                item.setItemId(c.getInt(c.getColumnIndexOrThrow("item_id")));
                item.setOrderId(c.getInt(c.getColumnIndexOrThrow("order_id")));
                item.setMedicineId(c.getInt(c.getColumnIndexOrThrow("medicine_id")));
                item.setMedicineName(c.getString(c.getColumnIndexOrThrow("medicine_name")));
                item.setBatchNumber(c.getString(c.getColumnIndexOrThrow("batch_number")));
                item.setQuantity(c.getInt(c.getColumnIndexOrThrow("quantity")));
                item.setUnitPrice(c.getDouble(c.getColumnIndexOrThrow("unit_price")));
                items.add(item);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return items;
    }

    public void updateOrderStatus(int orderId, String newStatus) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", newStatus);
        db.update("orders", cv, "order_id = ?", new String[]{String.valueOf(orderId)});
        db.close();
    }

    private Order readOrderFromCursor(Cursor c) {
        Order o = new Order();
        o.setOrderId(c.getInt(c.getColumnIndexOrThrow("order_id")));
        o.setUsername(c.getString(c.getColumnIndexOrThrow("username")));
        o.setFullName(c.getString(c.getColumnIndexOrThrow("fullname")));
        o.setAddress(c.getString(c.getColumnIndexOrThrow("address")));
        o.setContactNo(c.getString(c.getColumnIndexOrThrow("contactno")));
        o.setPincode(c.getInt(c.getColumnIndexOrThrow("pincode")));
        o.setDate(c.getString(c.getColumnIndexOrThrow("date")));
        o.setTime(c.getString(c.getColumnIndexOrThrow("time")));
        o.setTotalAmount(c.getDouble(c.getColumnIndexOrThrow("amount")));
        o.setOrderType(c.getString(c.getColumnIndexOrThrow("otype")));
        o.setStatus(c.getString(c.getColumnIndexOrThrow("status")));
        o.setPrescriptionUri(c.getString(c.getColumnIndexOrThrow("prescription_uri")));
        o.setCreatedAt(c.getString(c.getColumnIndexOrThrow("created_at")));
        return o;
    }

    // =========================================================================
    // CUSTOMER PROFILE & DASHBOARD HELPERS
    // =========================================================================

    public CustomerProfile getCustomerProfile(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT username, email, phone, full_name, address, pincode FROM users WHERE username = ?",
                    new String[]{username});
            if (c.moveToFirst()) {
                CustomerProfile profile = new CustomerProfile();
                profile.setUsername(c.getString(0));
                profile.setEmail(c.getString(1));
                profile.setPhone(c.getString(2));
                profile.setFullName(c.getString(3));
                profile.setAddress(c.getString(4));
                profile.setPincode(c.getString(5));
                return profile;
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return null;
    }

    public void updateCustomerProfile(CustomerProfile profile) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", profile.getEmail());
        cv.put("phone", profile.getPhone());
        cv.put("full_name", profile.getFullName());
        cv.put("address", profile.getAddress());
        cv.put("pincode", profile.getPincode());
        db.update("users", cv, "username = ?", new String[]{profile.getUsername()});
        db.close();
    }

    public int getTotalCustomersCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM users WHERE role = 'customer' OR role IS NULL", null);
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
        return 0;
    }

    // =========================================================================
    // ADMIN AUTHENTICATION & MANAGEMENT HELPERS
    // =========================================================================

    public boolean hasAnyAdmin() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT username FROM users WHERE role = 'admin' LIMIT 1", null);
            return c.moveToFirst();
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
    }

    public boolean registerAdmin(String username, String email, String password) {
        if (isUsernameTaken(username)) {
            return false;
        }
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("email", email);
        cv.put("password", password);
        cv.put("role", "admin");

        SQLiteDatabase db = null;
        try {
            db = getWritableDatabase();
            long rowId = db.insert("users", null, cv);
            return rowId != -1;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    public boolean loginAdmin(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT username FROM users WHERE username = ? AND password = ? AND role = 'admin'",
                    new String[]{username, password});
            return c.moveToFirst();
        } finally {
            if (c != null) {
                c.close();
            }
            db.close();
        }
    }
}
