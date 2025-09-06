package com.expensetracking.messagereader;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.material.textfield.TextInputEditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final int SMS_PERMISSION_REQUEST_CODE = 1001;
    
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabRefresh;
    private LinearLayout layoutNoMessages;
    private LinearLayout layoutPermission;
    private MaterialButton btnGrantPermission;
    private MaterialToolbar toolbar;
    
    // Filter components
    private LinearLayout layoutFilter;
    private AutoCompleteTextView autoCompleteFilter;
    private LinearLayout layoutDateRange;
    private TextInputEditText editTextStartDate;
    private TextInputEditText editTextEndDate;
    
    private TransactionPagerAdapter pagerAdapter;
    private List<TransactionMessage> transactions;
    private DateFilter currentFilter = DateFilter.getDefault();
    private DateFilter.DateRange customDateRange;
    
    // Google Drive integration
    private GoogleAuthHelper googleAuthHelper;
    private GoogleSheetsService googleSheetsService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initializeViews();
        setupToolbar();
        setupViewPager();
        setupSwipeRefresh();
        setupFilter();
        setupClickListeners();
        setupGoogleDrive();
        
        checkSmsPermission();
        
        // Perform initial sync if needed (after user grants permissions)
        if (googleAuthHelper.isSignedIn()) {
            InitialSyncService.performInitialSyncIfNeeded(this);
        }
    }

    private void initializeViews() {
        viewPager = findViewById(R.id.viewPager);
        tabLayout = findViewById(R.id.tabLayout);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        fabRefresh = findViewById(R.id.fabRefresh);
        layoutNoMessages = findViewById(R.id.layoutNoMessages);
        layoutPermission = findViewById(R.id.layoutPermission);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);
        toolbar = findViewById(R.id.toolbar);
        
        // Filter components
        layoutFilter = findViewById(R.id.layoutFilter);
        autoCompleteFilter = findViewById(R.id.autoCompleteFilter);
        layoutDateRange = findViewById(R.id.layoutDateRange);
        editTextStartDate = findViewById(R.id.editTextStartDate);
        editTextEndDate = findViewById(R.id.editTextEndDate);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.messages_title));
        }
    }

    private void setupViewPager() {
        pagerAdapter = new TransactionPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);
        
        // Connect TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("CREDITS");
                    break;
                case 1:
                    tab.setText("WITHDRAW");
                    break;
                case 2:
                    tab.setText("PURCHASE");
                    break;
                case 3:
                    tab.setText("TRANSFER");
                    break;
            }
        }).attach();
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeResources(
            R.color.purple_500,
            R.color.teal_200
        );
        swipeRefreshLayout.setOnRefreshListener(this::loadMessages);
    }

    private void setupFilter() {
        // Setup filter dropdown
        String[] filterOptions = {
            DateFilter.CURRENT_WEEK.getDisplayName(),
            DateFilter.LAST_WEEK.getDisplayName(),
            DateFilter.CURRENT_MONTH.getDisplayName(),
            DateFilter.LAST_MONTH.getDisplayName(),
            DateFilter.CURRENT_YEAR.getDisplayName(),
            DateFilter.DATE_RANGE.getDisplayName()
        };
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, filterOptions);
        autoCompleteFilter.setAdapter(adapter);
        autoCompleteFilter.setText(DateFilter.getDefault().getDisplayName(), false);
        
        autoCompleteFilter.setOnItemClickListener((parent, view, position, id) -> {
            String selectedFilter = (String) parent.getItemAtPosition(position);
            DateFilter filter = getDateFilterFromDisplayName(selectedFilter);
            onFilterChanged(filter);
        });
        
        // Setup date pickers
        setupDatePicker(editTextStartDate);
        setupDatePicker(editTextEndDate);
    }

    private void setupDatePicker(TextInputEditText editText) {
        editText.setOnClickListener(v -> showDatePicker(editText));
    }

    private void showDatePicker(TextInputEditText editText) {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(selectedYear, selectedMonth, selectedDay);
                    
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    editText.setText(sdf.format(selectedDate.getTime()));
                    
                    // Update custom date range if both dates are set
                    updateCustomDateRange();
                }, year, month, day);
        
        datePickerDialog.show();
    }

    private void updateCustomDateRange() {
        if (currentFilter == DateFilter.DATE_RANGE) {
            String startDateStr = editTextStartDate.getText().toString();
            String endDateStr = editTextEndDate.getText().toString();
            
            if (!startDateStr.isEmpty() && !endDateStr.isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    Date startDate = sdf.parse(startDateStr);
                    Date endDate = sdf.parse(endDateStr);
                    
                    // Set time to start and end of day
                    Calendar startCal = Calendar.getInstance();
                    startCal.setTime(startDate);
                    startCal.set(Calendar.HOUR_OF_DAY, 0);
                    startCal.set(Calendar.MINUTE, 0);
                    startCal.set(Calendar.SECOND, 0);
                    startCal.set(Calendar.MILLISECOND, 0);
                    
                    Calendar endCal = Calendar.getInstance();
                    endCal.setTime(endDate);
                    endCal.set(Calendar.HOUR_OF_DAY, 23);
                    endCal.set(Calendar.MINUTE, 59);
                    endCal.set(Calendar.SECOND, 59);
                    endCal.set(Calendar.MILLISECOND, 999);
                    
                    customDateRange = new DateFilter.DateRange(startCal.getTime(), endCal.getTime());
                    applyDateFilter();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private DateFilter getDateFilterFromDisplayName(String displayName) {
        for (DateFilter filter : DateFilter.values()) {
            if (filter.getDisplayName().equals(displayName)) {
                return filter;
            }
        }
        return DateFilter.getDefault();
    }

    private void onFilterChanged(DateFilter filter) {
        currentFilter = filter;
        
        if (filter == DateFilter.DATE_RANGE) {
            layoutDateRange.setVisibility(View.VISIBLE);
        } else {
            layoutDateRange.setVisibility(View.GONE);
            applyDateFilter();
        }
    }

    private void applyDateFilter() {
        if (transactions != null) {
            updateAllFragments(transactions);
        }
    }

    private void setupClickListeners() {
        fabRefresh.setOnClickListener(v -> loadMessages());
        btnGrantPermission.setOnClickListener(v -> requestSmsPermission());
    }

    private void checkSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) 
                == PackageManager.PERMISSION_GRANTED) {
            loadMessages();
        } else {
            showPermissionLayout();
        }
    }

    private void requestSmsPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.READ_SMS},
                SMS_PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == SMS_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "SMS permission granted", Toast.LENGTH_SHORT).show();
                loadMessages();
            } else {
                Toast.makeText(this, "SMS permission denied", Toast.LENGTH_SHORT).show();
                showPermissionLayout();
            }
        }
    }

    private void loadMessages() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) 
                != PackageManager.PERMISSION_GRANTED) {
            showPermissionLayout();
            return;
        }

        swipeRefreshLayout.setRefreshing(true);
        
        new LoadMessagesTask().execute();
    }

    private void showPermissionLayout() {
        layoutPermission.setVisibility(View.VISIBLE);
        layoutNoMessages.setVisibility(View.GONE);
        viewPager.setVisibility(View.GONE);
        layoutFilter.setVisibility(View.GONE);
    }

    private void showMessagesLayout() {
        layoutPermission.setVisibility(View.GONE);
        layoutFilter.setVisibility(View.VISIBLE);
        viewPager.setVisibility(View.VISIBLE);
    }

    private void showNoMessagesLayout() {
        layoutPermission.setVisibility(View.GONE);
        layoutFilter.setVisibility(View.VISIBLE);
        layoutNoMessages.setVisibility(View.VISIBLE);
        viewPager.setVisibility(View.GONE);
    }

    private void onTransactionClick(TransactionMessage transaction) {
        // You can implement transaction details view here
        String message = String.format("%s: %s", 
            transaction.getTypeDisplayName(), 
            transaction.getFormattedAmount());
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void updateAllFragments(List<TransactionMessage> transactions) {
        // Get current date range
        DateFilter.DateRange currentDateRange = getCurrentDateRange();
        
        // Update all fragments with the new transaction data
        for (int i = 0; i < pagerAdapter.getItemCount(); i++) {
            try {
                // Get the fragment from the ViewPager2
                Fragment fragment = getSupportFragmentManager()
                        .findFragmentByTag("f" + pagerAdapter.getItemId(i));
                if (fragment instanceof TransactionListFragment) {
                    TransactionListFragment transactionFragment = (TransactionListFragment) fragment;
                    transactionFragment.setTransactions(transactions);
                    transactionFragment.setDateRange(currentDateRange);
                    transactionFragment.setOnTransactionClickListener(this::onTransactionClick);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private DateFilter.DateRange getCurrentDateRange() {
        if (currentFilter == DateFilter.DATE_RANGE) {
            return customDateRange;
        } else {
            return currentFilter.getDateRange();
        }
    }

    private class LoadMessagesTask extends AsyncTask<Void, Void, List<TransactionMessage>> {
        @Override
        protected List<TransactionMessage> doInBackground(Void... voids) {
            return SmsUtils.getBankingTransactionMessages(MainActivity.this);
        }

        @Override
        protected void onPostExecute(List<TransactionMessage> loadedTransactions) {
            swipeRefreshLayout.setRefreshing(false);
            
            transactions = loadedTransactions;
            
            if (transactions == null || transactions.isEmpty()) {
                showNoMessagesLayout();
            } else {
                // Sort transactions by timestamp (newest first)
                Collections.sort(transactions, (t1, t2) -> Long.compare(t2.getTimestamp(), t1.getTimestamp()));
                
                // Update all fragments with the new transactions
                updateAllFragments(transactions);
                showMessagesLayout();
            }
        }
    }

    private void setupGoogleDrive() {
        googleAuthHelper = new GoogleAuthHelper(this);
        googleSheetsService = new GoogleSheetsService(this);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_sync_drive) {
            syncWithGoogleDrive();
            return true;
        } else if (id == R.id.action_download_drive) {
            downloadFromGoogleDrive();
            return true;
        } else if (id == R.id.action_sign_out) {
            signOutFromGoogleDrive();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == GoogleAuthHelper.REQUEST_CODE_SIGN_IN) {
            googleAuthHelper.handleSignInResult(data, new GoogleAuthHelper.AuthCallback() {
                @Override
                public void onSignInSuccess(GoogleSignInAccount account) {
                    Toast.makeText(MainActivity.this, "Signed in successfully: " + account.getEmail(), Toast.LENGTH_SHORT).show();
                    // Auto-sync current transactions to Google Drive
                    if (transactions != null && !transactions.isEmpty()) {
                        syncWithGoogleDrive();
                    }
                }

                @Override
                public void onSignInFailed(String error) {
                    Toast.makeText(MainActivity.this, "Sign-in failed: " + error, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void syncWithGoogleDrive() {
        if (!googleAuthHelper.isSignedIn()) {
            googleAuthHelper.signIn(new GoogleAuthHelper.AuthCallback() {
                @Override
                public void onSignInSuccess(GoogleSignInAccount account) {
                    performSync();
                }

                @Override
                public void onSignInFailed(String error) {
                    Toast.makeText(MainActivity.this, "Please sign in to Google Drive first", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        
        performSync();
    }

    private void performSync() {
        if (transactions == null || transactions.isEmpty()) {
            Toast.makeText(this, "No transactions to sync", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Syncing to Google Sheets...", Toast.LENGTH_SHORT).show();
        
        googleSheetsService.uploadTransactionsToSheets(transactions, new GoogleSheetsService.SheetsOperationCallback() {
            @Override
            public void onSuccess(String result) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Sync completed successfully!", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Sync failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void downloadFromGoogleDrive() {
        if (!googleAuthHelper.isSignedIn()) {
            Toast.makeText(this, "Please sign in to Google Drive first", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Download feature coming soon with Google Sheets integration", Toast.LENGTH_SHORT).show();
    }

    private void mergeTransactions(List<TransactionMessage> downloadedTransactions) {
        // Simple merge logic - in production, implement proper duplicate detection
        if (transactions == null) {
            transactions = downloadedTransactions;
        } else {
            for (TransactionMessage newTransaction : downloadedTransactions) {
                boolean exists = false;
                for (TransactionMessage existing : transactions) {
                    if (existing.getTimestamp() == newTransaction.getTimestamp() &&
                        existing.getAmount() == newTransaction.getAmount()) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    transactions.add(newTransaction);
                }
            }
        }
        
        // Sort and update UI
        Collections.sort(transactions, (t1, t2) -> Long.compare(t2.getTimestamp(), t1.getTimestamp()));
        updateAllFragments(transactions);
        showMessagesLayout();
    }

    private void signOutFromGoogleDrive() {
        googleAuthHelper.signOut(() -> {
            Toast.makeText(MainActivity.this, "Signed out from Google Drive", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (googleSheetsService != null) {
            googleSheetsService.shutdown();
        }
    }
}

