package com.receipttagger.app.ui.list;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.receipttagger.app.R;
import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.util.MoneyFormatter;

import java.util.ArrayList;
import java.util.List;

public class ReceiptGridAdapter extends RecyclerView.Adapter<ReceiptGridAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Receipt receipt);
    }

    private final List<Receipt> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public ReceiptGridAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Receipt> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_receipt_thumb, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Receipt receipt = items.get(position);
        Glide.with(holder.itemView.getContext())
                .load(receipt.imagePath)
                .placeholder(R.drawable.ic_receipt_placeholder)
                .centerCrop()
                .into(holder.thumbnail);
        holder.amount.setText(MoneyFormatter.format(receipt.amount));
        holder.submittedBadge.setVisibility(receipt.isSubmitted ? View.VISIBLE : View.GONE);
        holder.cardContainer.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(receipt);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View cardContainer;
        final ImageView thumbnail;
        final TextView amount;
        final TextView submittedBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardContainer = itemView.findViewById(R.id.cardContainer);
            thumbnail = itemView.findViewById(R.id.imageThumbnail);
            amount = itemView.findViewById(R.id.textAmount);
            submittedBadge = itemView.findViewById(R.id.textSubmittedBadge);
        }
    }
}
