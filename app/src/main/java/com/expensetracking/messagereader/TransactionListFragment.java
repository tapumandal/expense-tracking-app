package com.expensetracking.messagereader;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TransactionListFragment extends Fragment {
    private static final String ARG_TRANSACTION_TYPE = "transaction_type";
    
    private RecyclerView recyclerViewTransactions;
    private LinearLayout layoutEmpty;
    private TransactionAdapter transactionAdapter;
    private TransactionMessage.TransactionType transactionType;
    private List<TransactionMessage> allTransactions;
    private OnTransactionClickListener listener;
    private DateFilter.DateRange dateRange;

    public interface OnTransactionClickListener {
        void onTransactionClick(TransactionMessage transaction);
    }

    public static TransactionListFragment newInstance(TransactionMessage.TransactionType type) {
        TransactionListFragment fragment = new TransactionListFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_TRANSACTION_TYPE, type);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            transactionType = (TransactionMessage.TransactionType) getArguments().getSerializable(ARG_TRANSACTION_TYPE);
        }
        allTransactions = new ArrayList<>();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_transaction_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        recyclerViewTransactions = view.findViewById(R.id.recyclerViewTransactions);
        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        
        setupRecyclerView();
        filterTransactions();
    }

    private void setupRecyclerView() {
        transactionAdapter = new TransactionAdapter();
        transactionAdapter.setOnTransactionClickListener(transaction -> {
            if (listener != null) {
                listener.onTransactionClick(transaction);
            }
        });
        
        recyclerViewTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewTransactions.setAdapter(transactionAdapter);
    }

    public void setTransactions(List<TransactionMessage> transactions) {
        this.allTransactions = transactions != null ? transactions : new ArrayList<>();
        filterTransactions();
    }

    public void setOnTransactionClickListener(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void setDateRange(DateFilter.DateRange dateRange) {
        this.dateRange = dateRange;
        filterTransactions();
    }

    private void filterTransactions() {
        if (allTransactions == null || allTransactions.isEmpty()) {
            showEmptyState();
            return;
        }

        List<TransactionMessage> filteredTransactions = new ArrayList<>();
        for (TransactionMessage transaction : allTransactions) {
            // Filter by transaction type
            if (transaction.getType() == transactionType) {
                // Filter by date range if set
                if (dateRange == null || dateRange.isInRange(new Date(transaction.getTimestamp()))) {
                    filteredTransactions.add(transaction);
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            showEmptyState();
        } else {
            showTransactions(filteredTransactions);
        }
    }

    private void showEmptyState() {
        recyclerViewTransactions.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    private void showTransactions(List<TransactionMessage> transactions) {
        recyclerViewTransactions.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        transactionAdapter.setTransactions(transactions);
    }
}
