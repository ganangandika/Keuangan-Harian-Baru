package com.ganangandika.keuangan

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Tx(val type: String, val title: String, val amount: Long, val date: Long)

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("keuangan", MODE_PRIVATE) }
    private val items = mutableListOf<Tx>()
    private lateinit var content: LinearLayout
    private val idLocale = Locale("in", "ID")
    private fun rupiah(n: Long) = NumberFormat.getCurrencyInstance(idLocale).format(n).replace(",00", "")
    private fun date(t: Long) = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale).format(Date(t))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        load()
        showHome()
    }

    private fun load() {
        items.clear()
        val raw = prefs.getString("transactions", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(Tx(o.getString("type"), o.getString("title"), o.getLong("amount"), o.getLong("date")))
            }
        } catch (_: Exception) { }
    }

    private fun save() {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("type", it.type).put("title", it.title)
                .put("amount", it.amount).put("date", it.date))
        }
        prefs.edit().putString("transactions", arr.toString()).apply()
    }

    private fun balance() = items.sumOf { if (it.type == "Pemasukan") it.amount else -it.amount }
    private fun total(type: String) = items.filter { it.type == type }.sumOf { it.amount }

    private fun base(title: String) {
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 32)
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        scroll.addView(content)
        setContentView(scroll)
        text(title, 25, Color.rgb(25, 45, 75), true)
    }

    private fun text(value: String, size: Float = 16f, color: Int = Color.DKGRAY, bold: Boolean = false) {
        content.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 8)
        })
    }

    private fun button(label: String, action: () -> Unit) {
        content.addView(Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        })
    }

    private fun showHome() {
        base("Catatan Keuangan Harian")
        text("Saldo saat ini", 15f, Color.GRAY)
        text(rupiah(balance()), 30f, Color.rgb(20, 115, 75), true)
        text("Pemasukan: ${rupiah(total("Pemasukan"))}   •   Pengeluaran: ${rupiah(total("Pengeluaran"))}", 14f)
        button("+ Tambah Pemasukan") { addTransaction("Pemasukan") }
        button("− Tambah Pengeluaran") { addTransaction("Pengeluaran") }
        button("Riwayat Transaksi") { showHistory() }
        button("Laporan Keuangan") { showReport() }
        button("Hapus Semua Data") {
            AlertDialog.Builder(this).setTitle("Hapus semua data?")
                .setMessage("Semua transaksi di perangkat ini akan dihapus.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ -> items.clear(); save(); showHome() }.show()
        }
        text("Data tersimpan di HP ini dan dapat digunakan tanpa internet.", 12f, Color.GRAY)
    }

    private fun addTransaction(type: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 8, 24, 0)
        }
        val titleInput = EditText(this).apply { hint = "Keterangan (contoh: Gaji / Makan)" }
        val amountInput = EditText(this).apply {
            hint = "Nominal (angka)"
            inputType = 2
        }
        val categories = if (type == "Pemasukan")
            arrayOf("Gaji", "Usaha", "Bonus", "Lainnya")
        else arrayOf("Makanan", "Transportasi", "Belanja", "Tagihan", "Lainnya")
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, categories)
        }
        box.addView(titleInput); box.addView(amountInput); box.addView(spinner)
        AlertDialog.Builder(this).setTitle(type).setView(box)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val amount = amountInput.text.toString().toLongOrNull()
                val title = titleInput.text.toString().ifBlank { spinner.selectedItem.toString() }
                if (amount == null || amount <= 0) {
                    Toast.makeText(this, "Masukkan nominal yang benar", Toast.LENGTH_LONG).show()
                } else {
                    items.add(0, Tx(type, title, amount, System.currentTimeMillis()))
                    save(); showHome()
                }
            }.show()
    }

    private fun showHistory() {
        base("Riwayat Transaksi")
        if (items.isEmpty()) text("Belum ada transaksi.")
        items.forEachIndexed { index, tx ->
            val sign = if (tx.type == "Pemasukan") "+" else "−"
            text("$sign ${rupiah(tx.amount)}  •  ${tx.title}", 17f,
                if (tx.type == "Pemasukan") Color.rgb(20, 130, 80) else Color.rgb(190, 65, 65), true)
            text("${tx.type}  |  ${date(tx.date)}", 12f, Color.GRAY)
            content.addView(View(this).apply { setBackgroundColor(Color.LTGRAY) },
                LinearLayout.LayoutParams(-1, 1))
        }
        button("Kembali") { showHome() }
    }

    private fun showReport() {
        base("Laporan Keuangan")
        text("Total pemasukan", 15f, Color.GRAY)
        text(rupiah(total("Pemasukan")), 23f, Color.rgb(20, 130, 80), true)
        text("Total pengeluaran", 15f, Color.GRAY)
        text(rupiah(total("Pengeluaran")), 23f, Color.rgb(190, 65, 65), true)
        text("Saldo akhir", 15f, Color.GRAY)
        text(rupiah(balance()), 27f, Color.rgb(25, 45, 75), true)
        text("Jumlah transaksi: ${items.size}")
        button("Kembali") { showHome() }
    }
}
