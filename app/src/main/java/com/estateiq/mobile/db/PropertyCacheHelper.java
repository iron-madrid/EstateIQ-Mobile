package com.estateiq.mobile.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.estateiq.mobile.model.Property;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;

public class PropertyCacheHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "estateiq_cache.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_FEED_CACHE = "feed_cache";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_PROPERTY_ID = "property_id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_LOCATION = "location";
    public static final String COLUMN_CITY = "city";
    public static final String COLUMN_STATE = "state";
    public static final String COLUMN_PRICE = "price";
    public static final String COLUMN_PRICE_LABEL = "price_label";
    public static final String COLUMN_BHK = "bhk";
    public static final String COLUMN_BATHS = "baths";
    public static final String COLUMN_SQFT = "sqft";
    public static final String COLUMN_PARKING = "parking";
    public static final String COLUMN_TYPE = "type";
    public static final String COLUMN_IMAGE = "image";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_AI_MATCH = "ai_match_json";
    public static final String COLUMN_PRICE_INTEL = "price_intel_json";
    public static final String COLUMN_LIVE_SCORE = "live_score_json";
    public static final String COLUMN_CACHED_AT = "cached_at";

    private static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_FEED_CACHE + " ("
                    + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COLUMN_PROPERTY_ID + " TEXT UNIQUE NOT NULL, "
                    + COLUMN_NAME + " TEXT NOT NULL, "
                    + COLUMN_LOCATION + " TEXT, "
                    + COLUMN_CITY + " TEXT, "
                    + COLUMN_STATE + " TEXT, "
                    + COLUMN_PRICE + " REAL, "
                    + COLUMN_PRICE_LABEL + " TEXT, "
                    + COLUMN_BHK + " INTEGER, "
                    + COLUMN_BATHS + " INTEGER, "
                    + COLUMN_SQFT + " INTEGER, "
                    + COLUMN_PARKING + " INTEGER, "
                    + COLUMN_TYPE + " TEXT, "
                    + COLUMN_IMAGE + " TEXT, "
                    + COLUMN_DESCRIPTION + " TEXT, "
                    + COLUMN_AI_MATCH + " TEXT, "
                    + COLUMN_PRICE_INTEL + " TEXT, "
                    + COLUMN_LIVE_SCORE + " TEXT, "
                    + COLUMN_CACHED_AT + " INTEGER NOT NULL"
                    + ");";

    private static PropertyCacheHelper instance;
    private final Gson gson = new Gson();

    public static synchronized PropertyCacheHelper getInstance(Context context) {
        if (instance == null) {
            instance = new PropertyCacheHelper(context.getApplicationContext());
        }
        return instance;
    }

    private PropertyCacheHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FEED_CACHE);
        onCreate(db);
    }

    public synchronized void saveFeedCache(@NonNull List<Property> properties) {
        if (properties.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Keep the top listings fresh
            db.delete(TABLE_FEED_CACHE, null, null);
            long now = System.currentTimeMillis();

            for (Property p : properties) {
                if (p == null || p.getId() == null) continue;
                ContentValues v = new ContentValues();
                v.put(COLUMN_PROPERTY_ID, p.getId());
                v.put(COLUMN_NAME, p.getName() != null ? p.getName() : "");
                v.put(COLUMN_LOCATION, p.getLocation());
                v.put(COLUMN_CITY, p.getCity());
                v.put(COLUMN_STATE, p.getState());
                v.put(COLUMN_PRICE, (double) p.getPrice());
                v.put(COLUMN_PRICE_LABEL, p.getPriceLabel());
                v.put(COLUMN_BHK, p.getBhk());
                v.put(COLUMN_BATHS, p.getBaths());
                v.put(COLUMN_SQFT, p.getSqft());
                v.put(COLUMN_PARKING, p.getParking());
                v.put(COLUMN_TYPE, p.getType());
                v.put(COLUMN_IMAGE, p.getImage());
                v.put(COLUMN_DESCRIPTION, p.getDescription());
                if (p.getAiMatch() != null) {
                    v.put(COLUMN_AI_MATCH, gson.toJson(p.getAiMatch()));
                }
                if (p.getPriceIntelligence() != null) {
                    v.put(COLUMN_PRICE_INTEL, gson.toJson(p.getPriceIntelligence()));
                }
                if (p.getLiveScore() != null) {
                    v.put(COLUMN_LIVE_SCORE, gson.toJson(p.getLiveScore()));
                }
                v.put(COLUMN_CACHED_AT, now);

                db.insertWithOnConflict(TABLE_FEED_CACHE, null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public synchronized List<Property> getCachedFeed() {
        List<Property> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(TABLE_FEED_CACHE, null, null, null, null, null, COLUMN_ID + " ASC");
            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndex(COLUMN_PROPERTY_ID);
                int nameIdx = cursor.getColumnIndex(COLUMN_NAME);
                int locIdx = cursor.getColumnIndex(COLUMN_LOCATION);
                int cityIdx = cursor.getColumnIndex(COLUMN_CITY);
                int stateIdx = cursor.getColumnIndex(COLUMN_STATE);
                int priceIdx = cursor.getColumnIndex(COLUMN_PRICE);
                int priceLabelIdx = cursor.getColumnIndex(COLUMN_PRICE_LABEL);
                int bhkIdx = cursor.getColumnIndex(COLUMN_BHK);
                int bathsIdx = cursor.getColumnIndex(COLUMN_BATHS);
                int sqftIdx = cursor.getColumnIndex(COLUMN_SQFT);
                int parkingIdx = cursor.getColumnIndex(COLUMN_PARKING);
                int typeIdx = cursor.getColumnIndex(COLUMN_TYPE);
                int imgIdx = cursor.getColumnIndex(COLUMN_IMAGE);
                int descIdx = cursor.getColumnIndex(COLUMN_DESCRIPTION);
                int aiIdx = cursor.getColumnIndex(COLUMN_AI_MATCH);
                int priceIntelIdx = cursor.getColumnIndex(COLUMN_PRICE_INTEL);
                int liveIdx = cursor.getColumnIndex(COLUMN_LIVE_SCORE);

                do {
                    Property p = new Property();
                    p.setId(idIdx != -1 ? cursor.getString(idIdx) : null);
                    p.setName(nameIdx != -1 ? cursor.getString(nameIdx) : null);
                    p.setLocation(locIdx != -1 ? cursor.getString(locIdx) : null);
                    p.setCity(cityIdx != -1 ? cursor.getString(cityIdx) : null);
                    p.setState(stateIdx != -1 ? cursor.getString(stateIdx) : null);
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

                    if (aiIdx != -1 && !cursor.isNull(aiIdx)) {
                        try {
                            p.setAiMatch(gson.fromJson(cursor.getString(aiIdx), Property.AiMatch.class));
                        } catch (Exception ignored) {}
                    }
                    if (priceIntelIdx != -1 && !cursor.isNull(priceIntelIdx)) {
                        try {
                            p.setPriceIntelligence(gson.fromJson(cursor.getString(priceIntelIdx), Property.PriceIntelligence.class));
                        } catch (Exception ignored) {}
                    }
                    if (liveIdx != -1 && !cursor.isNull(liveIdx)) {
                        try {
                            p.setLiveScore(gson.fromJson(cursor.getString(liveIdx), Property.LiveScore.class));
                        } catch (Exception ignored) {}
                    }

                    list.add(p);
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
        }
        return list;
    }

    public synchronized void deletePropertyFromCache(String propertyId) {
        if (propertyId == null) return;
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_FEED_CACHE, COLUMN_PROPERTY_ID + " = ?", new String[]{propertyId});
        } catch (Exception ignored) {}
    }

    public synchronized void clearFeedCache() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_FEED_CACHE, null, null);
        } catch (Exception ignored) {}
    }
}
