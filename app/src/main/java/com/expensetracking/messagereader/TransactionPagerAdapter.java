package com.expensetracking.messagereader;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class TransactionPagerAdapter extends FragmentStateAdapter {
    private static final int TAB_COUNT = 4;
    
    public TransactionPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return TransactionListFragment.newInstance(TransactionMessage.TransactionType.CREDIT);
            case 1:
                return TransactionListFragment.newInstance(TransactionMessage.TransactionType.CASH_WITHDRAWAL);
            case 2:
                return TransactionListFragment.newInstance(TransactionMessage.TransactionType.PURCHASE);
            case 3:
                return TransactionListFragment.newInstance(TransactionMessage.TransactionType.FUND_TRANSFER_OUT);
            default:
                return TransactionListFragment.newInstance(TransactionMessage.TransactionType.CREDIT);
        }
    }

    @Override
    public int getItemCount() {
        return TAB_COUNT;
    }
}
