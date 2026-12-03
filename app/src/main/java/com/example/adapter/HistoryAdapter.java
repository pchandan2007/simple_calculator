package com.example.adapter;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.HistoryItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying saved calculation history cards.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    public interface OnHistoryActionListener {
        void onItemSelected(HistoryItem item);

        void onCopyResult(HistoryItem item);

        void onDeleteItem(HistoryItem item);
    }

    private final List<HistoryItem> items = new ArrayList<>();
    private final OnHistoryActionListener listener;

    public HistoryAdapter(OnHistoryActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<HistoryItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryItem item = items.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTimestamp;
        private final TextView tvExpression;
        private final TextView tvResult;
        private final ImageButton btnCopy;
        private final ImageButton btnDelete;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTimestamp = itemView.findViewById(R.id.tv_item_timestamp);
            tvExpression = itemView.findViewById(R.id.tv_item_expression);
            tvResult = itemView.findViewById(R.id.tv_item_result);
            btnCopy = itemView.findViewById(R.id.btn_item_copy);
            btnDelete = itemView.findViewById(R.id.btn_item_delete);
        }

        void bind(HistoryItem item, OnHistoryActionListener listener) {
            CharSequence relativeTime = DateUtils.getRelativeTimeSpanString(
                    item.getTimestamp(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
            );
            tvTimestamp.setText(relativeTime);
            tvExpression.setText(item.getExpression());
            tvResult.setText("= " + item.getResult());

            itemView.setOnClickListener(v -> listener.onItemSelected(item));
            btnCopy.setOnClickListener(v -> listener.onCopyResult(item));
            btnDelete.setOnClickListener(v -> listener.onDeleteItem(item));
        }
    }
}
