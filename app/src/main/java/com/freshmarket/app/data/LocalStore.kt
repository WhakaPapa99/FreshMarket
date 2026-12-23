package com.freshmarket.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class LocalStore(context: Context) : SQLiteOpenHelper(context, "freshmarket_local.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE carrito_local (
            producto_id INTEGER PRIMARY KEY, nombre_es TEXT NOT NULL, nombre_en TEXT NOT NULL,
            descripcion_es TEXT NOT NULL, descripcion_en TEXT NOT NULL, categoria TEXT NOT NULL,
            categoria_en TEXT NOT NULL DEFAULT '',
            precio REAL NOT NULL, stock INTEGER NOT NULL, imagen_url TEXT, cantidad INTEGER NOT NULL CHECK(cantidad > 0))""")
        db.execSQL("""CREATE TABLE favoritos_local (
            producto_id INTEGER PRIMARY KEY, nombre_es TEXT NOT NULL, nombre_en TEXT NOT NULL,
            descripcion_es TEXT NOT NULL, descripcion_en TEXT NOT NULL, categoria TEXT NOT NULL,
            categoria_en TEXT NOT NULL DEFAULT '',
            precio REAL NOT NULL, stock INTEGER NOT NULL, imagen_url TEXT)""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE carrito_local ADD COLUMN categoria_en TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE favoritos_local ADD COLUMN categoria_en TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE carrito_local SET categoria_en = CASE categoria WHEN 'Lácteos' THEN 'Dairy' WHEN 'Frutería' THEN 'Produce' WHEN 'Panadería' THEN 'Bakery' WHEN 'Bebidas' THEN 'Drinks' WHEN 'Carnicería' THEN 'Butcher' WHEN 'Despensa' THEN 'Pantry' WHEN 'Frutos secos' THEN 'Nuts' ELSE categoria END")
            db.execSQL("UPDATE favoritos_local SET categoria_en = CASE categoria WHEN 'Lácteos' THEN 'Dairy' WHEN 'Frutería' THEN 'Produce' WHEN 'Panadería' THEN 'Bakery' WHEN 'Bebidas' THEN 'Drinks' WHEN 'Carnicería' THEN 'Butcher' WHEN 'Despensa' THEN 'Pantry' WHEN 'Frutos secos' THEN 'Nuts' ELSE categoria END")
        }
    }

    @Synchronized fun cart(): List<CartItem> = readableDatabase.rawQuery("SELECT * FROM carrito_local ORDER BY nombre_es", null).use { c ->
        buildList {
            while (c.moveToNext()) add(CartItem(readProduct(c), c.getInt(c.getColumnIndexOrThrow("cantidad"))))
        }
    }

    @Synchronized fun favorites(): List<Product> = readableDatabase.rawQuery("SELECT * FROM favoritos_local ORDER BY nombre_es", null).use { c ->
        buildList { while (c.moveToNext()) add(readProduct(c)) }
    }

    @Synchronized fun isFavorite(id: Int) = readableDatabase.rawQuery("SELECT 1 FROM favoritos_local WHERE producto_id=?", arrayOf(id.toString())).use { it.moveToFirst() }

    @Synchronized fun toggleFavorite(product: Product): Boolean {
        val db = writableDatabase
        return if (isFavorite(product.id)) {
            db.delete("favoritos_local", "producto_id=?", arrayOf(product.id.toString())); false
        } else {
            db.insertWithOnConflict("favoritos_local", null, values(product), SQLiteDatabase.CONFLICT_REPLACE); true
        }
    }

    @Synchronized fun add(product: Product, delta: Int = 1): Int {
        val current = cart().firstOrNull { it.product.id == product.id }?.quantity ?: 0
        val next = (current + delta).coerceIn(0, product.stock.coerceAtLeast(0))
        val db = writableDatabase
        if (next == 0) db.delete("carrito_local", "producto_id=?", arrayOf(product.id.toString()))
        else db.insertWithOnConflict("carrito_local", null, values(product).apply { put("cantidad", next) }, SQLiteDatabase.CONFLICT_REPLACE)
        return next
    }

    @Synchronized fun setQuantity(item: CartItem, quantity: Int) {
        val db = writableDatabase
        if (quantity <= 0) db.delete("carrito_local", "producto_id=?", arrayOf(item.product.id.toString()))
        else db.update("carrito_local", ContentValues().apply { put("cantidad", quantity); put("stock", item.product.stock) }, "producto_id=?", arrayOf(item.product.id.toString()))
    }

    @Synchronized fun clearCart() { writableDatabase.delete("carrito_local", null, null) }

    private fun values(p: Product) = ContentValues().apply {
        put("producto_id", p.id); put("nombre_es", p.nameEs); put("nombre_en", p.nameEn)
        put("descripcion_es", p.descriptionEs); put("descripcion_en", p.descriptionEn)
        put("categoria", p.categoryEs); put("categoria_en", p.categoryEn)
        put("precio", p.price); put("stock", p.stock); put("imagen_url", p.imageUrl)
    }

    private fun readProduct(c: android.database.Cursor) = Product(
        id = c.getInt(c.getColumnIndexOrThrow("producto_id")),
        nameEs = c.getString(c.getColumnIndexOrThrow("nombre_es")),
        nameEn = c.getString(c.getColumnIndexOrThrow("nombre_en")),
        descriptionEs = c.getString(c.getColumnIndexOrThrow("descripcion_es")),
        descriptionEn = c.getString(c.getColumnIndexOrThrow("descripcion_en")),
        categoryEs = c.getString(c.getColumnIndexOrThrow("categoria")),
        categoryEn = c.getString(c.getColumnIndexOrThrow("categoria_en")),
        price = c.getDouble(c.getColumnIndexOrThrow("precio")),
        stock = c.getInt(c.getColumnIndexOrThrow("stock")),
        imageUrl = c.getString(c.getColumnIndexOrThrow("imagen_url"))
    )
}
