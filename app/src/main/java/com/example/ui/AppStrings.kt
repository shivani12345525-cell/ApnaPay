package com.example.ui

data class AppStrings(
    val isHindi: Boolean
) {
    val home get() = if (isHindi) "होम" else "Home"
    val pay get() = if (isHindi) "भुगतान" else "Pay"
    val history get() = if (isHindi) "इतिहास" else "History"
    val profile get() = if (isHindi) "प्रोफ़ाइल" else "Profile"

    val demoBadge get() = if (isHindi) "डेमो वॉलेट" else "Demo Wallet"
    val greetingPrefix get() = if (isHindi) "नमस्ते," else "Namaste,"
    val walletBalance get() = if (isHindi) "ApnaPay वॉलेट बैलेंस" else "ApnaPay Wallet Balance"
    val addMoney get() = if (isHindi) "पैसे जोड़ें" else "Add Money"
    val myQr get() = if (isHindi) "मेरा QR" else "My QR"

    val quickActions get() = if (isHindi) "तुरंत भुगतान" else "Quick Actions"
    val scanAndPay get() = if (isHindi) "स्कैन और पे" else "Scan & Pay"
    val payContacts get() = if (isHindi) "कॉन्टैक्ट्स" else "Contacts"
    val toUpiOrMobile get() = if (isHindi) "UPI / मोबाइल" else "UPI / Mobile"
    val selfTopUp get() = if (isHindi) "बैंक से जोड़ें" else "Bank Top-up"

    val billsAndRecharges get() = if (isHindi) "बिल और रिचार्ज" else "Bills & Recharges"
    val mobileRecharge get() = if (isHindi) "मोबाइल" else "Mobile"
    val electricity get() = if (isHindi) "बिजली" else "Electricity"
    val dth get() = if (isHindi) "DTH" else "DTH"
    val broadband get() = if (isHindi) "ब्रॉडबैंड" else "Broadband"

    val rewardsTitle get() = if (isHindi) "कैशबैक और रिवॉर्ड्स" else "Cashback & Rewards"
    val totalCashback get() = if (isHindi) "कुल कैशबैक कमाया" else "Total cashback earned"
    val recentActivity get() = if (isHindi) "हाल के लेन-देन" else "Recent Activity"
    val viewAll get() = if (isHindi) "सभी देखें" else "View All"

    val payAndContacts get() = if (isHindi) "भुगतान और संपर्क" else "Pay & Contacts"
    val searchContacts get() = if (isHindi) "नाम, नंबर या UPI ID खोजें" else "Search name, mobile or UPI ID"
    val payAnyUpiOrMobile get() = if (isHindi) "UPI ID या मोबाइल नंबर पर भेजें" else "Pay any UPI ID or Mobile"
    val addContact get() = if (isHindi) "नया संपर्क" else "Add Contact"

    val transactionHistory get() = if (isHindi) "लेन-देन इतिहास" else "Transaction History"
    val totalSpent get() = if (isHindi) "कुल खर्च" else "Total Spent"
    val totalReceived get() = if (isHindi) "कुल प्राप्त" else "Total Added"
    val searchHistory get() = if (isHindi) "लेन-देन खोजें..." else "Search transactions..."

    val enterUpiPin get() = if (isHindi) "4-अंकीय UPI PIN डालें" else "Enter 4-Digit UPI PIN"
    val paymentSuccess get() = if (isHindi) "भुगतान सफल!" else "Payment Successful!"
    val done get() = if (isHindi) "हो गया" else "Done"
    val confirmPay get() = if (isHindi) "भुगतान करें" else "Proceed to Pay"

    val verifyMobileTitle get() = if (isHindi) "मोबाइल नंबर वेरिफाई करें" else "Verify Mobile Number"
    val sendOtp get() = if (isHindi) "डेमो OTP भेजें" else "Send Demo OTP"
    val verifyOtp get() = if (isHindi) "OTP वेरिफाई करें" else "Verify & Continue"

    val languageLabel get() = if (isHindi) "भाषा / Language" else "Language / भाषा"
    val switchLanguageHint get() = if (isHindi) "English में बदलें" else "हिंदी में बदलें"
}
