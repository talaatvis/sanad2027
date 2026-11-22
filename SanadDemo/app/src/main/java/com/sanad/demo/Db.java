package com.sanad.demo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

/** Local SQLite DB: patient history + prescription details (simulated data, as in the roadmap). */
public class Db extends SQLiteOpenHelper {
    public Db(Context c) { super(c, "sanad.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE patient(id INTEGER PRIMARY KEY, name TEXT, history TEXT)");
        d.execSQL("CREATE TABLE prescription(id INTEGER PRIMARY KEY AUTOINCREMENT, patient_id INTEGER, " +
                "drug TEXT, strength_mg REAL, form TEXT, dose TEXT, interval_hours INTEGER, notes TEXT)");
        d.execSQL("INSERT INTO patient VALUES(1,'Demo Patient','Hypercholesterolemia, Type 2 diabetes')");
        add(d, "Atorvastatin", 20, "Tablet", "1 tablet (20 mg)", 24, "Once daily in the evening");
        add(d, "Metformin", 500, "Tablet", "1 tablet (500 mg)", 12, "Twice daily with meals");
        add(d, "Amlodipine", 5, "Tablet", "1 tablet (5 mg)", 24, "Once daily in the morning");
    }
    private void add(SQLiteDatabase d, String drug, double mg, String form, String dose, int h, String notes) {
        ContentValues v = new ContentValues();
        v.put("patient_id", 1); v.put("drug", drug); v.put("strength_mg", mg); v.put("form", form);
        v.put("dose", dose); v.put("interval_hours", h); v.put("notes", notes);
        d.insert("prescription", null, v);
    }
    @Override public void onUpgrade(SQLiteDatabase d, int o, int n) { }

    public List<Rx> prescriptions() {
        List<Rx> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT drug,strength_mg,form,dose,interval_hours,notes FROM prescription WHERE patient_id=1", null)) {
            while (c.moveToNext())
                out.add(new Rx(c.getString(0), c.getDouble(1), c.getString(2), c.getString(3), c.getInt(4), c.getString(5)));
        }
        return out;
    }
}
