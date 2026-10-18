package com.estateiq.mobile.db;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import retrofit2.Call;
import retrofit2.Response;

public class FavoritesRepository {

    public interface Callback<T> {
        void onResult(T result);
    }

    private static FavoritesRepository instance;
    private final Context appContext;
    private final FavoritesDbHelper dbHelper;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    private FavoritesRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.dbHelper = new FavoritesDbHelper(this.appContext);
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static class FavoritesDbHelper extends android.database.sqlite.SQLiteOpenHelper {
        private static final String DATABASE_NAME = "estateiq.db";
        private static final int DATABASE_VERSION = 1;

        public static final String TABLE_FAVORITES = "favorites";
        public static final String COLUMN_ID = "_id";
        public static final String COLUMN_PROPERTY_ID = "property_id";
        public static final String COLUMN_NAME = "name";
        public static final String COLUMN_LOCATION = "location";
        public static final String COLUMN_CITY = "city";
        public static final String COLUMN_PRICE = "price";
        public static final String COLUMN_PRICE_LABEL = "price_label";
        public static final String COLUMN_BHK = "bhk";
        public static final String COLUMN_BATHS = "baths";
        public static final String COLUMN_SQFT = "sqft";
        public static final String COLUMN_PARKING = "parking";
        public static final String COLUMN_TYPE = "type";
        public static final String COLUMN_IMAGE = "image";
        public static final String COLUMN_DESCRIPTION = "description";
        public static final String COLUMN_CREATED_AT = "created_at";

        private static final String SQL_CREATE_TABLE =
                "CREATE TABLE " + TABLE_FAVORITES + " ("
                        + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COLUMN_PROPERTY_ID + " TEXT UNIQUE NOT NULL, "
                        + COLUMN_NAME + " TEXT NOT NULL, "
                        + COLUMN_LOCATION + " TEXT, "
                        + COLUMN_CITY + " TEXT, "
                        + COLUMN_PRICE + " REAL, "
                        + COLUMN_PRICE_LABEL + " TEXT, "
                        + COLUMN_BHK + " INTEGER, "
                        + COLUMN_BATHS + " INTEGER, "
                        + COLUMN_SQFT + " INTEGER, "
                        + COLUMN_PARKING + " INTEGER, "
                        + COLUMN_TYPE + " TEXT, "
                        + COLUMN_IMAGE + " TEXT, "
                        + COLUMN_DESCRIPTION + " TEXT, "
                        + COLUMN_CREATED_AT + " INTEGER NOT NULL"
                        + ");";

        private static final String SQL_DROP_TABLE =
                "DROP TABLE IF EXISTS " + TABLE_FAVORITES;

        public FavoritesDbHelper(@androidx.annotation.Nullable Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(android.database.sqlite.SQLiteDatabase db) {
            db.execSQL(SQL_CREATE_TABLE);
        }

        @Override
        public void onUpgrade(android.database.sqlite.SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL(SQL_DROP_TABLE);
            onCreate(db);
        }

        public synchronized boolean isFavorite(String propertyId) {
            if (propertyId == null) return false;
            android.database.sqlite.SQLiteDatabase db = getReadableDatabase();
            android.database.Cursor cursor = null;
            try {
                cursor = db.query(TABLE_FAVORITES, new String[]{COLUMN_PROPERTY_ID}, COLUMN_PROPERTY_ID + " = ?", new String[]{propertyId}, null, null, null);
                return cursor != null && cursor.moveToFirst();
            } finally {
                if (cursor != null) cursor.close();
            }
        }

        public synchronized long addFavorite(Property property) {
            if (property == null || property.getId() == null) return -1;
            android.database.sqlite.SQLiteDatabase db = getWritableDatabase();
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(COLUMN_PROPERTY_ID, property.getId());
            values.put(COLUMN_NAME, property.getName() != null ? property.getName() : "");
            values.put(COLUMN_LOCATION, property.getLocation());
            values.put(COLUMN_CITY, property.getCity());
            values.put(COLUMN_PRICE, (double) property.getPrice());
            values.put(COLUMN_PRICE_LABEL, property.getPriceLabel());
            values.put(COLUMN_BHK, property.getBhk());
            values.put(COLUMN_BATHS, property.getBaths());
            values.put(COLUMN_SQFT, property.getSqft());
            values.put(COLUMN_PARKING, property.getParking());
            values.put(COLUMN_TYPE, property.getType());
            values.put(COLUMN_IMAGE, property.getImage());
            values.put(COLUMN_DESCRIPTION, property.getDescription());
            values.put(COLUMN_CREATED_AT, System.currentTimeMillis());

            return db.insertWithOnConflict(TABLE_FAVORITES, null, values, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE);
        }

        public synchronized int removeFavorite(String propertyId) {
            if (propertyId == null) return 0;
            android.database.sqlite.SQLiteDatabase db = getWritableDatabase();
            return db.delete(TABLE_FAVORITES, COLUMN_PROPERTY_ID + " = ?", new String[]{propertyId});
        }

        public synchronized int getFavoritesCount() {
            android.database.sqlite.SQLiteDatabase db = getReadableDatabase();
            android.database.Cursor cursor = null;
            try {
                cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_FAVORITES, null);
                if (cursor != null && cursor.moveToFirst()) return cursor.getInt(0);
                return 0;
            } finally {
                if (cursor != null) cursor.close();
            }
        }

        public synchronized List<Property> getAllFavorites() {
            List<Property> favorites = new java.util.ArrayList<>();
            android.database.sqlite.SQLiteDatabase db = getReadableDatabase();
            android.database.Cursor cursor = null;
            try {
                cursor = db.query(TABLE_FAVORITES, null, null, null, null, null, COLUMN_CREATED_AT + " DESC");
                if (cursor != null && cursor.moveToFirst()) {
                    int idIdx = cursor.getColumnIndex(COLUMN_PROPERTY_ID);
                    int nameIdx = cursor.getColumnIndex(COLUMN_NAME);
                    int locIdx = cursor.getColumnIndex(COLUMN_LOCATION);
                    int cityIdx = cursor.getColumnIndex(COLUMN_CITY);
                    int priceIdx = cursor.getColumnIndex(COLUMN_PRICE);
                    int priceLabelIdx = cursor.getColumnIndex(COLUMN_PRICE_LABEL);
                    int bhkIdx = cursor.getColumnIndex(COLUMN_BHK);
                    int bathsIdx = cursor.getColumnIndex(COLUMN_BATHS);
                    int sqftIdx = cursor.getColumnIndex(COLUMN_SQFT);
                    int parkingIdx = cursor.getColumnIndex(COLUMN_PARKING);
                    int typeIdx = cursor.getColumnIndex(COLUMN_TYPE);
                    int imgIdx = cursor.getColumnIndex(COLUMN_IMAGE);
                    int descIdx = cursor.getColumnIndex(COLUMN_DESCRIPTION);

                    do {
                        Property p = new Property();
                        p.setId(idIdx != -1 ? cursor.getString(idIdx) : null);
                        p.setName(nameIdx != -1 ? cursor.getString(nameIdx) : null);
                        p.setLocation(locIdx != -1 ? cursor.getString(locIdx) : null);
                        p.setCity(cityIdx != -1 ? cursor.getString(cityIdx) : null);
                        p.setPrice(priceIdx != -1 ? (long) cursor.getDouble(priceIdx) : 0L);
                        p.setPriceLabel(priceLabelIdx != -1 ? cursor.getString(priceLabelIdx) : null);
                        p.setBhk(bhkIdx != -1 ? cursor.getInt(bhkIdx) : 0);
                        p.setBaths(bathsIdx != -1 ? cursor.getInt(bathsIdx) : 0);
                        p.setSqft(sqftIdx != -1 ? cursor.getInt(sqftIdx) : 0);
                        p.setParking(parkingIdx != -1 ? cursor.getInt(parkingIdx) : 0);
                        p.setType(typeIdx != -1 ? cursor.getString(typeIdx) : null);
                        p.setImage(imgIdx != -1 ? cursor.getString(imgIdx) : null);
                        p.setDescription(descIdx != -1 ? cursor.getString(descIdx) : null);
                        p.setVerified(true);
                        favorites.add(p);
                    } while (cursor.moveToNext());
                }
            } finally {
                if (cursor != null) cursor.close();
            }
            return favorites;
        }
    }

    public static synchronized FavoritesRepository getInstance(@NonNull Context context) {
        if (instance == null) {
            instance = new FavoritesRepository(context);
        }
        return instance;
    }

    public void isFavorite(@NonNull String propertyId, @NonNull Callback<Boolean> callback) {
        executorService.execute(() -> {
            boolean result = dbHelper.isFavorite(propertyId);
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public void toggle(@NonNull Property property, @NonNull Callback<Boolean> callback) {
        executorService.execute(() -> {
            boolean currentlyFavorite = dbHelper.isFavorite(property.getId());
            if (currentlyFavorite) {
                dbHelper.removeFavorite(property.getId());
            } else {
                dbHelper.addFavorite(property);
            }
            boolean isNowFavorite = !currentlyFavorite;

            // Sync with backend in background if user is logged in (fire-and-forget)
            SessionManager sessionManager = SessionManager.getInstance(appContext);
            if (sessionManager != null && sessionManager.isLoggedIn() && property.getId() != null) {
                String token = sessionManager.getAccessToken();
                String bearer = token != null ? "Bearer " + token : "";
                ApiClient.getApiService().toggleFavorite(bearer, property.getId()).enqueue(new retrofit2.Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                        // Backend synchronization completed
                    }

                    @Override
                    public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                        // Offline or transient network failure; local SQLite remains source of truth
                    }
                });
            }

            mainHandler.post(() -> callback.onResult(isNowFavorite));
        });
    }

    public void getAll(@NonNull Callback<List<Property>> callback) {
        executorService.execute(() -> {
            List<Property> favorites = dbHelper.getAllFavorites();
            mainHandler.post(() -> callback.onResult(favorites));
        });
    }

    public void removeById(@NonNull String propertyId) {
        executorService.execute(() -> {
            dbHelper.removeFavorite(propertyId);
        });
    }

    public void count(@NonNull Callback<Integer> callback) {
        executorService.execute(() -> {
            int count = dbHelper.getFavoritesCount();
            mainHandler.post(() -> callback.onResult(count));
        });
    }
}
