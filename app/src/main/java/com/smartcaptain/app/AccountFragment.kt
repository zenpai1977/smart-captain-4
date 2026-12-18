package com.smartcaptain.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.net.URLEncoder

class AccountFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_account, container, false)
        val prefs = requireContext().getSharedPreferences("SmartCaptainPrefs", Context.MODE_PRIVATE)

        val editMobile = view.findViewById<EditText>(R.id.editMobileNumber)
        val spinnerPassPlan = view.findViewById<Spinner>(R.id.spinnerPassPlan)
        val btnOpenUpi = view.findViewById<Button>(R.id.btnOpenUpi)
        val webViewQr = view.findViewById<WebView>(R.id.webViewQr)
        val txtUpiId = view.findViewById<TextView>(R.id.txtUpiId)
        val btnCopyUpi = view.findViewById<Button>(R.id.btnCopyUpi)
        val editUtr = view.findViewById<EditText>(R.id.editUtrNumber)
        val btnSubmitUtr = view.findViewById<Button>(R.id.btnSubmitUtr)
        val txtPassStatus = view.findViewById<TextView>(R.id.txtPassStatus)

        val upiId = "yespay.mabs0391619ikit0679@yesbankltd"
        val payeeName = "SmartCaptain"
        txtUpiId.text = "UPI ID: $upiId"

        val plans = arrayOf("1 Day Pass — ₹9 (Unlimited Rides)", "7 Days Pass — ₹49", "30 Days Pass — ₹149")
        val prices = arrayOf("9.00", "49.00", "149.00")

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, plans)
        spinnerPassPlan.adapter = adapter

        var selectedAmount = "9.00"
        var selectedPlanLabel = plans[0]

        fun buildUpiUri(amount: String, planLabel: String): Uri {
            val txnRef = "SC${System.currentTimeMillis()}"
            return Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", upiId)
                .appendQueryParameter("pn", payeeName)
                .appendQueryParameter("tr", txnRef)
                .appendQueryParameter("tn", planLabel)
                .appendQueryParameter("am", amount)
                .appendQueryParameter("cu", "INR")
                .build()
        }

        fun updateQrAndButton(amount: String, planLabel: String) {
            val cleanAmount = amount.removeSuffix(".00")
            btnOpenUpi.text = "Tap to Pay ₹$cleanAmount Directly on GPay / UPI App"
            val upiPayload = buildUpiUri(amount, planLabel).toString()
            val encodedPayload = URLEncoder.encode(upiPayload, "UTF-8")
            val qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=400x400&margin=10&data=$encodedPayload"
            webViewQr.loadUrl(qrUrl)
        }

        spinnerPassPlan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                selectedAmount = prices[position]
                selectedPlanLabel = plans[position]
                updateQrAndButton(selectedAmount, selectedPlanLabel)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        updateQrAndButton(selectedAmount, selectedPlanLabel)

        val savedMobile = prefs.getString("mobile_number", "") ?: ""
        if (savedMobile.isNotEmpty()) {
            editMobile.setText(savedMobile)
        }

        txtPassStatus.text = prefs.getString("pass_status", "No active pass found. Submit UTR to activate.")

        btnCopyUpi.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("UPI ID", upiId)
            clipboard.setPrimaryClip(clip)
            val cleanAmount = selectedAmount.removeSuffix(".00")
            Toast.makeText(requireContext(), "UPI ID Copied! Pay ₹$cleanAmount in GPay/PhonePe", Toast.LENGTH_LONG).show()
        }

        btnOpenUpi.setOnClickListener {
            val uri = buildUpiUri(selectedAmount, selectedPlanLabel)
            val intent = Intent(Intent.ACTION_VIEW, uri)
            try {
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "No UPI app found. Please scan QR or copy UPI ID.", Toast.LENGTH_SHORT).show()
            }
        }

        btnSubmitUtr.setOnClickListener {
            val mobile = editMobile.text.toString().trim()
            val utr = editUtr.text.toString().trim()

            if (mobile.length != 10) {
                Toast.makeText(requireContext(), "Enter a valid 10-digit mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (utr.length < 12) {
                Toast.makeText(requireContext(), "Enter a valid 12-digit UTR/UPI reference number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            prefs.edit()
                .putString("mobile_number", mobile)
                .putString("selected_plan", selectedPlanLabel)
                .putString("last_utr", utr)
                .putString("pass_status", "Pass Verification Pending for +91 $mobile ($selectedPlanLabel)")
                .apply()

            txtPassStatus.text = "Pass Verification Pending for +91 $mobile ($selectedPlanLabel)"
            Toast.makeText(requireContext(), "UTR Submitted Successfully!", Toast.LENGTH_SHORT).show()
        }

        return view
    }
}
