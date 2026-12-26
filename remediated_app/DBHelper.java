package com.example.luxevistaresort;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "LuxeVistaDB";
    private static final int DB_VERSION = 3;

    // OWASP-aligned PBKDF2-HMAC-SHA256 (requires minSdk >= 26; run off the UI thread)
    private static final String HASH_ALGO = "PBKDF2WithHmacSHA256";
    private static final String HASH_PREFIX = "pbkdf2_sha256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE, " +
                "password TEXT NOT NULL, " +
                "consent_given INTEGER NOT NULL DEFAULT 0, " +
                "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE bookings(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                "guest_name TEXT NOT NULL, " +
                "item_name TEXT NOT NULL, " +
                "booking_date TEXT NOT NULL, " +
                "guests INTEGER NOT NULL CHECK (guests BETWEEN 1 AND 20), " +
                "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Non-destructive migration: preserve existing user & booking records
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS bookings(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "guest_name TEXT, item_name TEXT, booking_date TEXT, guests TEXT)");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE users ADD COLUMN consent_given INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE users ADD COLUMN created_at TEXT");
            db.execSQL("ALTER TABLE bookings ADD COLUMN user_id INTEGER " +
                    "REFERENCES users(id) ON DELETE CASCADE");
        }
    }

    public boolean insertUser(String name, String email, String password, boolean consentGiven) {
        if (!consentGiven || isBlank(name) || isBlank(email) || password == null) {
            return false;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches() || password.length() < 8) {
            return false;
        }

        String passwordHash = hashPassword(password);
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("email", normalizedEmail);
        values.put("password", passwordHash);
        values.put("consent_given", 1);
        values.put("created_at", Instant.now().toString());

        // Atomic conflict handling eliminates the check-then-insert race condition
        long result = db.insertWithOnConflict("users", null, values, SQLiteDatabase.CONFLICT_IGNORE);
        return result != -1;
    }

    /**
     * Returns authenticated user ID, or -1 if credentials are invalid or legacy plaintext.
     */
    public long authenticateUser(String email, String password) {
        if (isBlank(email) || password == null) {
            return -1;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = this.getReadableDatabase();

        try (Cursor cursor = db.rawQuery(
                "SELECT id, password FROM users WHERE email = ?",
                new String[]{normalizedEmail})) {
            if (!cursor.moveToFirst()) {
                return -1;
            }
            long userId = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            String stored = cursor.getString(cursor.getColumnIndexOrThrow("password"));
            return verifyPassword(password, stored) ? userId : -1;
        }
    }

    public boolean insertBooking(long userId, String guestName, String itemName,
                                 String bookingDate, int guests) {
        if (userId <= 0 || isBlank(guestName) || isBlank(itemName)
                || !isValidIsoDate(bookingDate) || guests < 1 || guests > 20) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("guest_name", guestName.trim());
        values.put("item_name", itemName.trim());
        values.put("booking_date", bookingDate.trim());
        values.put("guests", guests);
        return db.insert("bookings", null, values) != -1;
    }

    // Scoped strictly to the authenticated user (fixes cross-guest exposure)
    public String getBookingsForUser(long userId) {
        if (userId <= 0) {
            return "Authentication required.";
        }
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder builder = new StringBuilder();

        try (Cursor cursor = db.rawQuery(
                "SELECT guest_name, item_name, booking_date, guests " +
                        "FROM bookings WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)})) {
            if (!cursor.moveToFirst()) {
                return "No bookings yet.";
            }
            int guestIdx = cursor.getColumnIndexOrThrow("guest_name");
            int itemIdx = cursor.getColumnIndexOrThrow("item_name");
            int dateIdx = cursor.getColumnIndexOrThrow("booking_date");
            int countIdx = cursor.getColumnIndexOrThrow("guests");

            do {
                builder.append("• ").append(cursor.getString(itemIdx))
                        .append("\n   Guest: ").append(cursor.getString(guestIdx))
                        .append(" | Date: ").append(cursor.getString(dateIdx))
                        .append(" | Guests: ").append(cursor.getString(countIdx))
                        .append("\n\n");
            } while (cursor.moveToNext());
        }
        return builder.toString();
    }

    // Supports retention cleanup / account deletion requests (erasure hygiene)
    public boolean deleteUserAccount(long userId) {
        if (userId <= 0) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("bookings", "user_id = ?", new String[]{String.valueOf(userId)});
            int deleted = db.delete("users", "id = ?", new String[]{String.valueOf(userId)});
            db.setTransactionSuccessful();
            return deleted > 0;
        } finally {
            db.endTransaction();
        }
    }

    private static String hashPassword(String password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        return HASH_PREFIX + "$" + ITERATIONS + "$"
                + Base64.encodeToString(salt, Base64.NO_WRAP) + "$"
                + Base64.encodeToString(hash, Base64.NO_WRAP);
    }

    private static boolean verifyPassword(String password, String stored) {
        if (stored == null) return false;
        String[] parts = stored.split("\\$");
        // Rejects legacy plaintext passwords (forces reset instead of insecure fallback)
        if (parts.length != 4 || !HASH_PREFIX.equals(parts[0])) {
            return false;
        }
        int iterations;
        try {
            iterations = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        if (iterations < 100_000) return false;

        byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
        byte[] expectedHash = Base64.decode(parts[3], Base64.NO_WRAP);
        byte[] actualHash = pbkdf2(password, salt, iterations);
        return MessageDigest.isEqual(actualHash, expectedHash);
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        char[] chars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, iterations, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGO);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
            Arrays.fill(chars, '\0');
        }
    }

    private static boolean isValidIsoDate(String dateStr) {
        if (isBlank(dateStr)) return false;
        try {
            LocalDate.parse(dateStr.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}