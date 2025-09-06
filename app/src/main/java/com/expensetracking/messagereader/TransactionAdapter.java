package com.expensetracking.messagereader;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {
    private List<TransactionMessage> transactions;
    private OnTransactionClickListener listener;

    public interface OnTransactionClickListener {
        void onTransactionClick(TransactionMessage transaction);
    }

    public TransactionAdapter() {
        this.transactions = new ArrayList<>();
    }

    public void setTransactions(List<TransactionMessage> transactions) {
        this.transactions = transactions != null ? transactions : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnTransactionClickListener(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        TransactionMessage transaction = transactions.get(position);
        holder.bind(transaction);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    class TransactionViewHolder extends RecyclerView.ViewHolder {
        private TextView textViewType;
        private TextView textViewAmount;
        private TextView textViewDescription;
        private TextView textViewDate;
        private TextView textViewBalance;
        private TextView textViewAccount;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewType = itemView.findViewById(R.id.textViewType);
            textViewAmount = itemView.findViewById(R.id.textViewAmount);
            textViewDescription = itemView.findViewById(R.id.textViewDescription);
            textViewDate = itemView.findViewById(R.id.textViewDate);
            textViewBalance = itemView.findViewById(R.id.textViewBalance);
            textViewAccount = itemView.findViewById(R.id.textViewAccount);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTransactionClick(transactions.get(position));
                    }
                }
            });
        }

        public void bind(TransactionMessage transaction) {
            textViewType.setText(transaction.getTypeIcon() + " " + transaction.getTypeDisplayName());
            textViewDescription.setText(transaction.getDescription());
            textViewDate.setText(transaction.getFormattedDate());
            textViewBalance.setText("Balance: " + transaction.getFormattedBalance());
            
            if (transaction.getAccountNumber() != null) {
                textViewAccount.setText("A/C: " + transaction.getAccountNumber());
            } else {
                textViewAccount.setText("");
            }

            // Set amount with color coding
            if (transaction.isCredit()) {
                textViewAmount.setText("+" + transaction.getFormattedAmount());
                textViewAmount.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_green_dark));
            } else {
                textViewAmount.setText("-" + transaction.getFormattedAmount());
                textViewAmount.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_red_dark));
            }
        }
    }
}
