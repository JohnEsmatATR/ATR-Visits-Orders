package com.akhnaton.foodvisits.ui.home.returns

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.akhnaton.foodvisits.R
import com.akhnaton.foodvisits.data.model.getItemDetailsReturn.PRICES
import com.akhnaton.foodvisits.databinding.ItemPriceBinding
import com.akhnaton.foodvisits.shared.NumberUtils

class PricesAdapter(
    private val prices: MutableList<PRICES>,
    private val listener: OnPriceSelected
) : RecyclerView.Adapter<PricesAdapter.ViewHolder>() {

    interface OnPriceSelected {
        fun onPriceSelected(price: PRICES)
    }

    inner class ViewHolder(
        private val binding: ItemPriceBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        return ViewHolder(
            ItemPriceBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount() = prices.size

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {

        val item = prices[position]

        with(holder.itemView) {

            val binding = ItemPriceBinding.bind(this)

            binding.rbOperand.text =
                "${context.getString(R.string.return_price)} ${NumberUtils.money(item.OPERAND.toDoubleOrNull() ?: 0.0)} ${context.getString(R.string.currency)}"

            binding.tvCustPrice.text =
                "${context.getString(R.string.customer_price)} ${NumberUtils.money(item.CUST_PRICE.toDoubleOrNull() ?: 0.0)} ${context.getString(R.string.currency)}"

            binding.rbOperand.isChecked = item.isSelected

            binding.rbOperand.setOnClickListener {

                prices.forEach { it.isSelected = false }

                item.isSelected = true

                notifyDataSetChanged()

                listener.onPriceSelected(item)
            }
        }
    }
}