# Expense Tracker Android App

A comprehensive Material Design Android application built in Java that automatically processes SMS banking messages, extracts transaction data, and syncs it to Google Drive Excel files for expense tracking and analysis.

## Features

- **Automatic SMS Processing**: Intelligently parses banking SMS messages to extract transaction details
- **Google Drive Integration**: Automatically syncs transaction data to Excel files in Google Drive
- **Real-time SMS Monitoring**: Detects new banking SMS messages and adds them to the Excel file
- **Transaction Categorization**: Categorizes transactions into Credits, Withdrawals, Purchases, and Transfers
- **Excel Reports with Summaries**: Generates detailed Excel files with transaction data and summary sheets
- **Material Design UI**: Modern, clean interface following Material Design guidelines
- **Date Filtering**: Filter transactions by week, month, year, or custom date ranges
- **Pull-to-Refresh**: Swipe down to refresh the transaction list
- **Offline Support**: Works offline and syncs when internet is available

## Screenshots

The app includes:
- Main message feed with Material Design cards
- Permission request screen
- Empty state when no messages are available
- Floating action button for manual refresh

## Setup Instructions

### 1. Clone and Build
```bash
git clone <repository-url>
cd expense-tracking-app
```
- Open in Android Studio
- Sync Gradle files

### 2. Google API Setup (Required for Google Sheets Integration)

**Note: Each user will store data in their own Google Drive account**

1. **Google Cloud Console Setup**
   - Go to [Google Cloud Console](https://console.cloud.google.com/)
   - Create a new project or select existing one
   - Enable the **Google Sheets API**

2. **Create OAuth 2.0 Credentials**
   - Navigate to **APIs & Services** → **Credentials**
   - Click **Create Credentials** → **OAuth 2.0 Client IDs**
   - Select **Android** as application type
   - Package name: `com.expensetracking.messagereader`
   - Get SHA-1 certificate fingerprint:
     ```bash
     # For debug keystore (development)
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
     
     # For release keystore (production)
     keytool -list -v -keystore /path/to/your/keystore.jks -alias your-alias
     ```

3. **Download Configuration**
   - Download the `google-services.json` file
   - Place it in the `app/` directory: `app/google-services.json`

4. **Privacy & Data Storage**
   - Each user authenticates with their own Google account
   - SMS transaction data is stored in the user's personal Google Drive
   - No data is shared between users or stored on external servers
   - Users have full control over their data

### 3. Install and Run
- Connect an Android device (API 26+) or start an emulator
- Run the app from Android Studio
- Grant SMS and Google account permissions when prompted

## Permissions

The app requires the following permissions:
- `READ_SMS`: To read SMS messages for transaction parsing
- `RECEIVE_SMS`: To monitor new SMS messages in real-time
- `INTERNET`: For Google Drive API communication
- `ACCESS_NETWORK_STATE`: To check network connectivity

## Usage

### Initial Setup
1. **First Launch**: The app will request SMS and Google Drive permissions
2. **Grant SMS Permission**: Allow access to read SMS messages
3. **Sign in to Google Drive**: Authenticate with your Google account
4. **Automatic Initial Sync**: The app will process all existing banking SMS messages and upload them to Google Drive

### Daily Usage
1. **View Transactions**: Browse categorized transactions (Credits, Withdrawals, Purchases, Transfers)
2. **Filter by Date**: Use date filters to view transactions for specific periods
3. **Automatic Sync**: New banking SMS messages are automatically detected and synced to Google Drive
4. **Manual Sync**: Use the cloud upload button to manually sync current data
5. **Download from Drive**: Use the cloud download button to fetch latest data from Google Drive

## Project Structure

```
app/
├── src/main/
│   ├── java/com/expensetracking/messagereader/
│   │   ├── MainActivity.java          # Main activity with UI and Google Drive integration
│   │   ├── TransactionMessage.java    # Transaction model class
│   │   ├── TransactionAdapter.java    # RecyclerView adapter for transactions
│   │   ├── MessageFilter.java         # SMS parsing and transaction extraction
│   │   ├── SmsUtils.java              # Utility class for reading SMS
│   │   ├── GoogleDriveService.java    # Google Drive API integration
│   │   ├── GoogleAuthHelper.java      # Google authentication helper
│   │   ├── SmsMonitoringService.java  # Real-time SMS monitoring
│   │   ├── DriveSyncWorker.java       # Background sync worker
│   │   ├── InitialSyncService.java    # Initial data sync service
│   │   └── InitialSyncWorker.java     # Initial sync background worker
│   ├── res/
│   │   ├── layout/
│   │   │   ├── activity_main.xml      # Main activity layout
│   │   │   └── item_message.xml       # Message item layout
│   │   ├── drawable/                  # Vector icons
│   │   ├── values/
│   │   │   ├── colors.xml             # Color definitions
│   │   │   ├── strings.xml            # String resources
│   │   │   └── themes.xml             # Material Design themes
│   │   └── xml/                       # Backup and data extraction rules
│   └── AndroidManifest.xml            # App manifest with permissions
└── build.gradle                       # App-level build configuration
```

## Key Components

### MainActivity
- Handles SMS and Google Drive permissions
- Manages UI state and transaction display
- Implements Google Drive authentication and sync
- Provides manual sync and download functionality

### GoogleDriveService
- Handles all Google Drive API operations
- Creates and updates Excel files with transaction data
- Generates summary sheets with expense analytics
- Manages file upload/download operations

### MessageFilter
- Parses banking SMS messages using regex patterns
- Extracts transaction details (amount, type, balance, etc.)
- Supports multiple transaction types (credits, withdrawals, purchases, transfers)

### SmsMonitoringService
- Real-time SMS monitoring broadcast receiver
- Automatically detects new banking SMS messages
- Triggers background sync to Google Drive

### TransactionMessage
- Model class representing a parsed banking transaction
- Includes transaction type, amount, balance, and metadata
- Provides formatting methods for display

## Material Design Features

- **Material Toolbar**: App bar with title
- **Material Cards**: Message items in card format
- **Floating Action Button**: Refresh button
- **SwipeRefreshLayout**: Pull-to-refresh functionality
- **Material Colors**: Consistent color scheme
- **Material Typography**: Proper text styling

## Excel File Structure

The app creates a comprehensive Excel file in your Google Drive with the following structure:

### Transactions Sheet
- **Date**: Transaction date and time
- **Type**: Transaction category (Credit, Withdrawal, Purchase, Transfer)
- **Amount**: Transaction amount in BDT
- **Description**: Transaction description/merchant name
- **Balance**: Account balance after transaction
- **Account Number**: Masked account number
- **Card Number**: Masked card number (if applicable)
- **Timestamp**: Raw timestamp for sorting

### Summary Sheet
- **Total Credits**: Sum and count of all credit transactions
- **Total Debits**: Sum and count of all debit transactions
- **Net Amount**: Credits minus debits
- **Generated Date**: Report generation timestamp

## Supported Banks

Currently supports SMS formats from major Bangladeshi banks:
- Eastern Bank Limited (EBL)
- Other banks can be added by extending the regex patterns in MessageFilter.java

## Future Enhancements

- Support for more bank SMS formats
- Advanced expense categorization
- Monthly/yearly expense reports
- Budget tracking and alerts
- Dark theme support
- Export to other formats (PDF, CSV)

## Requirements

- Android API level 21 (Android 5.0) or higher
- SMS permission granted by user
- Android device with SMS capability

## License

This project is for educational and personal use. Please ensure you comply with local privacy laws when using SMS reading functionality.
