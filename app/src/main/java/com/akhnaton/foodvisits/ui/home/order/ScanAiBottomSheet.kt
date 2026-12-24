package com.akhnaton.foodvisits.ui.home.order

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.media.ExifInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.akhnaton.foodvisits.R
import com.akhnaton.foodvisits.data.model.getStartOrderData.Product
import com.akhnaton.foodvisits.data.model.scanItems.ScanItem
import com.akhnaton.foodvisits.databinding.BottomSheetScanResultBinding
import com.akhnaton.foodvisits.databinding.ItemScanCardBinding
import com.akhnaton.foodvisits.databinding.ItemScanMatchBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ScanAiBottomSheet : BottomSheetDialogFragment() {

    class Choice(val product: Product, val nameAr: String)

    class Card(val item: ScanItem, val choices: MutableList<Choice>) {
        val selected = linkedMapOf<String, Int>()
        val confirmed = !item.needs_review && !item.selection_required && choices.isNotEmpty()
        val startQty = item.quantity.coerceAtLeast(1)

        init {
            if (confirmed) selected[choices.first().product.INVENTORY_ITEM_ID] = startQty
        }
    }

    private enum class Filter { ALL, REVIEW, READY }

    private var allProducts: List<Product> = emptyList()
    private var cards: List<Card> = emptyList()
    private var onAdd: ((List<Pair<Product, Int>>) -> Unit)? = null
    private var onNewScan: (() -> Unit)? = null
    private var filter = Filter.ALL

    private var animator: ObjectAnimator? = null
    private var _binding: BottomSheetScanResultBinding? = null
    private val binding get() = _binding!!
    private val cardAdapter = CardAdapter()

    companion object {
        private const val ARG_PATH = "path"

        fun newInstance(path: String) = ScanAiBottomSheet().apply {
            arguments = Bundle().apply { putString(ARG_PATH, path) }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val root = FrameLayout(requireContext())
        root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        inflater.inflate(R.layout.bottom_sheet_scan_ai, root, true)
        _binding = BottomSheetScanResultBinding.inflate(inflater, root, true)
        binding.root.isVisible = false
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false

        val path = arguments?.getString(ARG_PATH).orEmpty()
        view.findViewById<ImageView>(R.id.ivScan).setImageBitmap(loadPhoto(path))

        view.findViewById<View>(R.id.btnClose).setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.btnCancel).setOnClickListener { dismiss() }

        startScanLine(view.findViewById(R.id.flImage), view.findViewById(R.id.scanLine))
    }

    fun showResults(
        items: List<ScanItem>,
        products: List<Product>,
        onAdd: (List<Pair<Product, Int>>) -> Unit,
        onNewScan: () -> Unit
    ) {
        if (_binding == null) return
        val byId = products.associateBy { it.INVENTORY_ITEM_ID }
        val byCode = products.associateBy { it.ITEM_CODE.trim().replace("'", "") }
        allProducts = products
        cards = items.map { item ->
            val choices = item.matches.mapNotNull { match ->
                val product = byId[match.product?.INVENTORY_ITEM_ID] ?: byCode[match.code] ?: match.product
                product?.let { Choice(it, match.name_ar) }
            }.distinctBy { it.product.INVENTORY_ITEM_ID }
            Card(item, choices.toMutableList())
        }
        this.onAdd = onAdd
        this.onNewScan = onNewScan

        animator?.cancel()
        val root = view as ViewGroup
        root.getChildAt(0).isVisible = false
        binding.root.isVisible = true
        bindResults()
        android.util.Log.d("SCAN22", "cards=${cards.size}")
    }

    private fun bindResults() {
        binding.rvCards.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCards.adapter = cardAdapter
        binding.rvCards.itemAnimator = null

        binding.btnClose.setOnClickListener { dismiss() }
        binding.btnNewScan.setOnClickListener {
            dismiss()
            onNewScan?.invoke()
        }
        binding.btnAddSelected.setOnClickListener {
            val result = selection()
            dismiss()
            onAdd?.invoke(result)
        }

        binding.tvDetected.pill("#FFF3E8", "#777777")
        binding.tvReady.pill("#EAF8EE", "#777777")
        binding.tvReview.pill("#FFF3E8", "#777777")
        binding.tvDetected.text = "✨ ${cards.size} تم اكتشاف"
        binding.tvReady.text = "✓ ${cards.count { it.confirmed }} جاهزة"
        binding.tvReview.text = "! ${cards.count { !it.confirmed }} تحتاج مراجعة"

        binding.chipAll.setOnClickListener { applyFilter(Filter.ALL) }
        binding.chipReview.setOnClickListener { applyFilter(Filter.REVIEW) }
        binding.chipReady.setOnClickListener { applyFilter(Filter.READY) }

        applyFilter(filter)

        updateAddButton()
    }

    override fun onStart() {
        super.onStart()
        val sheet = (dialog as BottomSheetDialog).findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        ) ?: return
        sheet.layoutParams.height = (resources.displayMetrics.heightPixels * 0.75).toInt()
        BottomSheetBehavior.from(sheet).apply {
            skipCollapsed = true
            isDraggable = false
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun loadPhoto(path: String): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        val bitmap = BitmapFactory.decodeFile(path, options) ?: return null

        val degrees = when (
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun startScanLine(container: View, line: View) {
        container.post {
            if (_binding == null || binding.root.isVisible) return@post
            animator = ObjectAnimator.ofFloat(
                line, View.TRANSLATION_Y, 0f, (container.height - line.height).toFloat()
            ).apply {
                duration = 1500
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
        }
    }

    override fun onDestroyView() {
        animator?.cancel()
        _binding = null
        super.onDestroyView()
    }

    private fun applyFilter(value: Filter) {
        filter = value
        val chips = mapOf(
            Filter.ALL to (binding.chipAll to "الكل (${cards.size})"),
            Filter.REVIEW to (binding.chipReview to "تحتاج مراجعة (${cards.count { !it.confirmed }})"),
            Filter.READY to (binding.chipReady to "جاهزة (${cards.count { it.confirmed }})")
        )
        chips.forEach { (key, chip) ->
            chip.first.text = chip.second
            if (key == value) chip.first.pill(primary(), Color.WHITE)
            else chip.first.pill("#F2F2F4", "#222222")
        }
        cardAdapter.submit(
            cards.filter {
                when (filter) {
                    Filter.ALL -> true
                    Filter.REVIEW -> !it.confirmed
                    Filter.READY -> it.confirmed
                }
            }
        )
    }

    private fun selection(): List<Pair<Product, Int>> {
        val result = linkedMapOf<String, Pair<Product, Int>>()
        cards.forEach { card ->
            card.choices.forEach { choice ->
                val id = choice.product.INVENTORY_ITEM_ID
                card.selected[id]?.let { qty ->
                    result[id] = choice.product to (qty + (result[id]?.second ?: 0))
                }
            }
        }
        return result.values.toList()
    }

    private fun updateAddButton() {
        val count = selection().size
        binding.btnAddSelected.text = "إضافة الأصناف المحددة ($count)"
        binding.btnAddSelected.isEnabled = count > 0
        binding.btnAddSelected.alpha = if (count > 0) 1f else 0.5f
    }

    private fun manualSearch(card: Card) {
        ProductBottomSheet(
            allProducts.toMutableList(),
            object : ProductBottomSheet.OnProductSelected {
                override fun onSelected(product: Product) {
                    val id = product.INVENTORY_ITEM_ID
                    if (card.choices.none { it.product.INVENTORY_ITEM_ID == id }) {
                        card.choices.add(0, Choice(product, product.PRODUCT_NAME))
                    }
                    if (card.confirmed) card.selected.clear()
                    card.selected[id] = card.startQty
                    cardAdapter.notifyDataSetChanged()
                    updateAddButton()
                }
            }
        ).show(childFragmentManager, "scanSearch")
    }

    private fun primary() = ContextCompat.getColor(requireContext(), R.color.colorPrimary)

    private fun TextView.pill(background: String, text: String) =
        pill(Color.parseColor(background), Color.parseColor(text))

    private fun TextView.pill(background: Int, text: Int) {
        this.background = GradientDrawable().apply {
            cornerRadius = 100f * resources.displayMetrics.density
            setColor(background)
        }
        setTextColor(text)
    }

    private inner class CardAdapter : RecyclerView.Adapter<CardHolder>() {
        private var visible: List<Card> = emptyList()

        fun submit(list: List<Card>) {
            visible = list
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = CardHolder(
            ItemScanCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

        override fun getItemCount() = visible.size

        override fun onBindViewHolder(holder: CardHolder, position: Int) = holder.bind(visible[position])
    }

    private inner class CardHolder(private val card: ItemScanCardBinding) :
        RecyclerView.ViewHolder(card.root) {

        fun bind(data: Card) {
            card.tvName.text = data.item.name
            card.tvRaw.text = "النص المقروء: ${data.item.raw_line}"
            card.tvQty.text = "الكمية: ${data.startQty}"

            if (data.confirmed) {
                card.tvState.text = "✓ تطابق مؤكد"
                card.tvState.pill("#EAF8EE", "#2EB85C")
                card.root.strokeColor = Color.parseColor("#CDEFD7")
            } else {
                card.tvState.text = "⚠ يحتاج مراجعة"
                card.tvState.pill("#FFF3E8", "#F57C00")
                card.root.strokeColor = Color.parseColor("#FFE0C2")
            }

            card.tvHint.isVisible = !data.confirmed
            card.tvHint.text = when {
                data.choices.isEmpty() -> getString(R.string.scan_pick_item)
                data.choices.size == 1 -> "راجع الصنف ثم حدده"
                else -> "تم العثور على أكثر من صنف مطابق، اختر واحداً أو أكثر"
            }

            card.llMatches.removeAllViews()
            data.choices.forEach { addChoice(data, it) }
            if (data.choices.isEmpty()) addRawItem(data)
            card.btnSearch.setOnClickListener { manualSearch(data) }
        }
        private fun addRawItem(data: Card) {
            val row = ItemScanMatchBinding.inflate(
                LayoutInflater.from(card.root.context), card.llMatches, true
            )
            row.tvNameAr.text = data.item.name
            row.tvNameEn.isVisible = false
            row.tvCode.isVisible = false
            row.tvPrice.isVisible = false
            row.tvPublic.isVisible = false
            row.cbSelect.isVisible = false
            row.llQty.isVisible = false
            row.root.setOnClickListener { manualSearch(data) }
        }
        private fun addChoice(data: Card, choice: Choice) {
            val row = ItemScanMatchBinding.inflate(
                LayoutInflater.from(card.root.context), card.llMatches, true
            )
            val product = choice.product
            val id = product.INVENTORY_ITEM_ID

            row.tvNameAr.text = choice.nameAr
            row.tvNameEn.text = product.PRODUCT_NAME
            row.tvCode.text = "كود: ${product.ITEM_CODE}"
            row.tvPrice.text = "السعر: ${product.ITEM_PRICE}"
            row.tvPublic.text = "جمهور: ${product.CUST_PRICE}"
            row.tvCode.pill("#EEEEEE", "#222222")
            row.tvPrice.pill("#EAF8EE", "#2EB85C")
            row.tvPublic.pill("#E5F7FA", "#16B1C9")
            row.cbSelect.buttonTintList = ColorStateList.valueOf(primary())

            fun render() {
                val qty = data.selected[id]
                row.cbSelect.isChecked = qty != null
                row.llQty.isVisible = qty != null
                row.tvCount.text = qty?.toString().orEmpty()
                row.root.setCardBackgroundColor(
                    Color.parseColor(if (qty != null) "#FFF7F0" else "#F8F8F8")
                )
                row.root.strokeColor =
                    if (qty != null) Color.parseColor("#FFC48F") else Color.TRANSPARENT
            }

            row.root.setOnClickListener {
                if (data.selected.remove(id) == null) data.selected[id] = data.startQty
                render()
                updateAddButton()
            }
            row.btnPlus.setOnClickListener {
                data.selected[id] = (data.selected[id] ?: 0) + 1
                render()
            }
            row.btnMinus.setOnClickListener {
                data.selected[id] = ((data.selected[id] ?: 1) - 1).coerceAtLeast(1)
                render()
            }
            render()
        }
    }
}