package com.freshmarket.app.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.bumptech.glide.Glide
import com.freshmarket.app.MainActivity
import com.freshmarket.app.R
import com.freshmarket.app.data.CartItem
import com.freshmarket.app.data.CreateOrderRequest
import com.freshmarket.app.data.OrderLine
import com.freshmarket.app.data.Product
import com.freshmarket.app.data.StoreRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import java.text.NumberFormat
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

private fun Fragment.repo() = StoreRepository(requireContext())
private fun Fragment.dp(n: Int) = (n * resources.displayMetrics.density).toInt()
private fun Fragment.money(value: Double): String {
    val locale = if (resources.configuration.locales[0].language == "en") Locale.forLanguageTag("en-IE") else Locale.forLanguageTag("es-ES")
    return NumberFormat.getCurrencyInstance(locale).format(value)
}
private fun Fragment.column(): LinearLayout = LinearLayout(requireContext()).apply {
    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(6), dp(16), dp(12))
}
private fun Fragment.label(text: String, size: Float = 16f) = TextView(requireContext()).apply {
    this.text = text; textSize = size; setTextColor(0xFF25352D.toInt()); setPadding(0, dp(7), 0, dp(7))
}
private fun Fragment.message(text: String): View = TextView(requireContext()).apply {
    this.text = text; textSize = 16f; gravity = Gravity.CENTER; setTextColor(0xFF68756E.toInt()); setPadding(dp(24), dp(40), dp(24), dp(40))
}
private fun Fragment.button(text: String, action: () -> Unit) = Button(requireContext()).apply {
    this.text = text; isAllCaps = false; setOnClickListener { action() }
}

private class ItemsAdapter<T>(private var items: List<T>, private val render: (T, Int, ViewGroup) -> View) : RecyclerView.Adapter<ItemsAdapter<T>.Holder>() {
    inner class Holder(val container: ViewGroup) : RecyclerView.ViewHolder(container)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL })
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.container.removeAllViews()
        val gap = (6 * holder.container.resources.displayMetrics.density).toInt()
        holder.container.addView(render(items[position], position, holder.container), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(gap, gap, gap, gap) })
    }
    fun replace(next: List<T>) { items = next; notifyDataSetChanged() }
}

private fun Fragment.listView(adapter: RecyclerView.Adapter<*>): RecyclerView = RecyclerView(requireContext()).apply {
    val columns = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) 2 else 1
    layoutManager = GridLayoutManager(requireContext(), columns)
    this.adapter = adapter
    setPadding(0, dp(4), 0, dp(8)); clipToPadding = false
}

private fun Fragment.productCard(
    product: Product,
    language: String,
    favorite: Boolean,
    onFavorite: () -> Unit,
    quantity: Int? = null,
    onRemove: () -> Unit = {},
    onAdd: () -> Unit
): View {
    val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val card = LinearLayout(requireContext()).apply {
        orientation = if (landscape) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        gravity = if (landscape) Gravity.TOP else Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(16).toFloat()
        }
        elevation = dp(2).toFloat()
    }
    val image = ImageView(requireContext()).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(0xFFE7EEE9.toInt())
    }
    card.addView(image, LinearLayout.LayoutParams(
        dp(if (landscape) 80 else 88),
        dp(if (landscape) 80 else 88)
    ).apply {
        if (landscape) gravity = Gravity.CENTER_HORIZONTAL
    })
    if (!product.imageUrl.isNullOrBlank()) Glide.with(this).load(product.imageUrl).centerCrop().into(image)
    val info = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        if (landscape) setPadding(0, dp(6), 0, 0) else setPadding(dp(12), 0, 0, 0)
    }
    info.addView(label(product.name(language), 16f).apply { setTypeface(null, android.graphics.Typeface.BOLD); maxLines = 2 })
    info.addView(label("${money(product.price)}  ·  ${product.category(language)}", 13f))
    info.addView(label(product.description(language), 13f).apply { maxLines = 2; setTextColor(0xFF657168.toInt()) })
    val actions = LinearLayout(requireContext()).apply { gravity = Gravity.CENTER_VERTICAL }
    actions.addView(button(if (favorite) "♥" else "♡") { onFavorite() })
    if (quantity == null) {
        actions.addView(button(getString(R.string.add)) { onAdd() })
    } else {
        actions.addView(button("−") { onRemove() })
        actions.addView(TextView(requireContext()).apply {
            text = quantity.toString(); textSize = 15f; gravity = Gravity.CENTER
            setTextColor(0xFF176B52.toInt()); setTypeface(null, android.graphics.Typeface.BOLD)
            minWidth = dp(28)
        })
        actions.addView(button("+") { onAdd() })
    }
    info.addView(actions)
    card.addView(info, if (landscape) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(0, -2, 1f))
    card.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    return card
}

class CatalogFragment : Fragment() {
    private lateinit var repo: StoreRepository
    private var language = "es"
    private lateinit var adapter: ItemsAdapter<Product>
    private var all: List<Product> = emptyList()
    private lateinit var status: TextView

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: android.os.Bundle?): View {
        repo = repo()
        language = requireContext().getSharedPreferences("settings", 0).getString("language", "es") ?: "es"
        val root = column()
        val search = EditText(requireContext()).apply { hint = getString(R.string.search_hint); setSingleLine(true) }
        root.addView(search)
        status = label(getString(R.string.loading), 14f)
        root.addView(status)
        adapter = ItemsAdapter(emptyList()) { p, _, _ ->
            productCard(p, language, repo.local.isFavorite(p.id), {
                repo.local.toggleFavorite(p); adapter.notifyDataSetChanged()
            }, quantity = repo.local.cart().firstOrNull { it.product.id == p.id }?.quantity ?: 0,
                onRemove = { repo.local.add(p, -1); adapter.notifyDataSetChanged() },
                onAdd = {
                    val next = repo.local.add(p)
                    adapter.notifyDataSetChanged()
                    if (next > 0) Snackbar.make(requireView(), p.name(language) + " · " + next, Snackbar.LENGTH_SHORT).show()
                })
        }
        root.addView(listView(adapter), LinearLayout.LayoutParams(-1, 0, 1f))
        search.addTextChangedListener(SimpleTextWatcher { term ->
            val query = searchKey(term)
            adapter.replace(all.filter { searchKey(it.name(language)).contains(query) || searchKey(it.category(language)).contains(query) })
        })
        return root
    }

    override fun onResume() { super.onResume(); load() }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            status.text = getString(R.string.loading)
            try {
                all = repo.products(language).filter { it.stock > 0 }
                adapter.replace(all)
                status.text = if (all.isEmpty()) getString(R.string.empty_products) else ""
            } catch (_: Exception) {
                all = emptyList(); adapter.replace(emptyList())
                status.text = getString(R.string.offline_local)
            }
        }
    }
}

class FavoritesFragment : Fragment() {
    private lateinit var repo: StoreRepository
    private lateinit var adapter: ItemsAdapter<Product>
    private lateinit var countLabel: TextView
    private lateinit var listHost: LinearLayout
    private var language = "es"
    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: android.os.Bundle?): View {
        repo = repo(); language = requireContext().getSharedPreferences("settings", 0).getString("language", "es") ?: "es"
        adapter = ItemsAdapter(emptyList()) { p, _, _ ->
            productCard(p, language, true, { repo.local.toggleFavorite(p); refresh() }, onAdd = {
                val next = repo.local.add(p)
                Snackbar.make(requireView(), p.name(language) + " · " + next, Snackbar.LENGTH_SHORT).show()
            })
        }
        val root = column()
        val heading = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFE7F2EC.toInt()); cornerRadius = dp(18).toFloat()
            }
        }
        heading.addView(label(getString(R.string.favorites), 22f).apply {
            setTypeface(null, android.graphics.Typeface.BOLD); setTextColor(0xFF176B52.toInt())
        })
        heading.addView(label(getString(R.string.favorites_subtitle), 14f).apply { setPadding(0, 0, 0, dp(5)) })
        countLabel = label("", 13f).apply { setTextColor(0xFF176B52.toInt()) }
        heading.addView(countLabel)
        root.addView(heading)
        listHost = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listHost, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) })
        refresh()
        return root
    }
    override fun onResume() { super.onResume(); refresh() }
    private fun refresh() {
        if (!::listHost.isInitialized) return
        val products = repo.local.favorites()
        countLabel.text = getString(R.string.favorites_count, products.size)
        adapter.replace(products)
        listHost.removeAllViews()
        if (products.isEmpty()) {
            listHost.addView(TextView(requireContext()).apply {
                text = "♥\n\n${getString(R.string.empty_favorites)}"
                textSize = 17f; gravity = Gravity.CENTER; setTextColor(0xFF718078.toInt())
                layoutParams = LinearLayout.LayoutParams(-1, -1)
            })
        } else {
            listHost.addView(listView(adapter), LinearLayout.LayoutParams(-1, -1))
        }
    }
}

class CartFragment : Fragment() {
    private lateinit var repo: StoreRepository
    private lateinit var host: LinearLayout
    private lateinit var draft: android.content.SharedPreferences
    private var customerNameValue = ""
    private var addressValue = ""
    private var requestId = ""
    private var isSubmitting = false
    private var language = "es"
    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: android.os.Bundle?): View {
        repo = repo(); language = requireContext().getSharedPreferences("settings", 0).getString("language", "es") ?: "es"
        draft = requireContext().getSharedPreferences("cart_draft", 0)
        customerNameValue = draft.getString("customerName", "") ?: ""
        addressValue = draft.getString("address", "") ?: ""
        requestId = draft.getString("requestId", null) ?: UUID.randomUUID().toString().also {
            draft.edit().putString("requestId", it).apply()
        }
        host = column(); refresh(); return host
    }
    override fun onResume() { super.onResume(); if (::host.isInitialized) refresh() }

    private fun refresh() {
        if (!::host.isInitialized) return
        host.removeAllViews()
        val items = repo.local.cart()
        if (items.isEmpty()) { host.addView(message(getString(R.string.empty_cart))); return }
        val list = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        items.forEach { item ->
            val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(Color.WHITE); setPadding(dp(12), dp(9), dp(12), dp(9)) }
            val info = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
            info.addView(label(item.product.name(language), 16f).apply { setTypeface(null, android.graphics.Typeface.BOLD) })
            info.addView(label("${money(item.product.price)} × ${item.quantity} = ${money(item.product.price * item.quantity)}", 14f))
            if (item.quantity > item.product.stock) info.addView(label(getString(R.string.stock_unavailable), 13f).apply { setTextColor(0xFFAD3C32.toInt()) })
            row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button("−") { repo.local.setQuantity(item, item.quantity - 1); refresh() }.apply { isEnabled = !isSubmitting })
            row.addView(button("+") {
                if (item.quantity < item.product.stock) repo.local.setQuantity(item, item.quantity + 1)
                else Snackbar.make(host, getString(R.string.stock_limit), Snackbar.LENGTH_SHORT).show()
                refresh()
            }.apply { isEnabled = !isSubmitting })
            list.addView(row); list.addView(View(requireContext()).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(6)) })
        }
        val subtotal = items.sumOf { it.product.price * it.quantity }
        host.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        host.addView(label("${getString(R.string.subtotal)}: ${money(subtotal)}"))
        host.addView(label("${getString(R.string.vat)}: ${money(subtotal * .10)}"))
        host.addView(label("${getString(R.string.total)}: ${money(subtotal * 1.10)}", 18f).apply { setTypeface(null, android.graphics.Typeface.BOLD) })
        val name = EditText(requireContext()).apply {
            hint = getString(R.string.customer_name); setSingleLine(true); setText(customerNameValue); isEnabled = !isSubmitting
            addTextChangedListener(SimpleTextWatcher { value -> customerNameValue = value; draft.edit().putString("customerName", value).apply() })
        }
        val address = EditText(requireContext()).apply {
            hint = getString(R.string.address); setSingleLine(true); setText(addressValue); isEnabled = !isSubmitting
            addTextChangedListener(SimpleTextWatcher { value -> addressValue = value; draft.edit().putString("address", value).apply() })
        }
        host.addView(name); host.addView(address)
        host.addView(button(getString(R.string.checkout)) {
            if (name.text.isBlank() || address.text.isBlank()) {
                Snackbar.make(host, getString(R.string.customer_name) + " / " + getString(R.string.address), Snackbar.LENGTH_SHORT).show()
            } else checkout(items, subtotal * 1.10, name.text.toString(), address.text.toString())
        }.apply { isEnabled = !isSubmitting })
    }

    private fun checkout(items: List<CartItem>, total: Double, customer: String, address: String) {
        if (isSubmitting) return
        isSubmitting = true
        refresh()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = repo.checkout(CreateOrderRequest(customer, address, total, items.map { OrderLine(it.product.id, it.quantity, it.product.price) }, requestId))
                if (response.status == "ok") {
                    repo.local.clearCart()
                    customerNameValue = ""; addressValue = ""; requestId = UUID.randomUUID().toString()
                    draft.edit().putString("customerName", "").putString("address", "").putString("requestId", requestId).apply()
                    Snackbar.make(host, getString(R.string.order_success) + " #${response.pedidoId ?: ""}", Snackbar.LENGTH_LONG).show()
                } else {
                    val msg = if (response.status == "stock_conflict") getString(R.string.stock_conflict) else getString(R.string.order_failed)
                    Snackbar.make(host, msg, Snackbar.LENGTH_LONG).show()
                }
            } catch (error: retrofit2.HttpException) {
                val message = if (error.code() == 409) getString(R.string.stock_conflict) else getString(R.string.order_failed)
                Snackbar.make(host, message, Snackbar.LENGTH_LONG).show()
            } catch (_: Exception) {
                Snackbar.make(host, getString(R.string.order_failed), Snackbar.LENGTH_LONG).show()
            } finally {
                isSubmitting = false
                if (isAdded && ::host.isInitialized) refresh()
            }
        }
    }
}

class HistoryFragment : Fragment() {
    private lateinit var repo: StoreRepository
    private lateinit var host: LinearLayout
    private var loadJob: Job? = null
    private var loadGeneration = 0
    private var language = "es"
    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: android.os.Bundle?): View {
        repo = repo(); language = requireContext().getSharedPreferences("settings", 0).getString("language", "es") ?: "es"
        host = column(); return host
    }
    override fun onResume() { super.onResume(); if (::host.isInitialized) load() }
    private fun load() {
        loadJob?.cancel()
        val generation = ++loadGeneration
        host.removeAllViews()
        host.addView(ProgressBar(requireContext()))
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val orders = repo.history()
                if (generation != loadGeneration || !isAdded) return@launch
                host.removeAllViews()
                if (orders.isEmpty()) host.addView(message(getString(R.string.empty_history)))
                orders.forEach { order ->
                    host.addView(button("#${order.id}  ·  ${order.date}\n${order.customerName}  ·  ${money(order.total)}  ·  ${order.lineCount} items") {
                        val detail = order.lines.joinToString("\n") { "${it.quantity} × ${it.name(language)}  ${money(it.unitPrice * it.quantity)}" }
                        androidx.appcompat.app.AlertDialog.Builder(requireContext())
                            .setTitle("#${order.id} · ${money(order.total)}")
                            .setMessage(detail.ifBlank { getString(R.string.empty_history) })
                            .setPositiveButton(android.R.string.ok, null).show()
                    })
                }
            } catch (_: CancellationException) {
                return@launch
            } catch (_: Exception) {
                if (generation != loadGeneration || !isAdded) return@launch
                host.removeAllViews()
                host.addView(message(getString(R.string.network_error)))
            }
        }
    }
}

private fun searchKey(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace("\\p{Mn}+".toRegex(), "").lowercase(Locale.ROOT)

private class SimpleTextWatcher(private val changed: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString().orEmpty()) }
    override fun afterTextChanged(s: android.text.Editable?) = Unit
}
