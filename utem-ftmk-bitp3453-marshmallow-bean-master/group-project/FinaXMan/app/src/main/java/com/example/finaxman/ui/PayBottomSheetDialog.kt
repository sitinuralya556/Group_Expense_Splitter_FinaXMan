package com.example.finaxman.ui

import android.os.Bundle
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.example.finaxman.api.supabase.SupabaseResult
import com.example.finaxman.data.entity.Settlement
import com.example.finaxman.databinding.DialogPayBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PayBottomSheetDialog : BottomSheetDialogFragment() {

    private lateinit var binding: DialogPayBinding

    private var debtorId = -1
    private var payerId = -1
    private var groupId = -1
    private var maxAmount = 0.0
    private var payerName = ""
    
    var onPaymentSuccess: (() -> Unit)? = null

    private val settlementRepository by lazy {
        com.example.finaxman.data.repository.SettlementRepository(
            com.example.finaxman.data.remote.SettlementRemoteDataSource()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogPayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        debtorId = requireArguments().getInt("DEBTOR_ID")
        payerId = requireArguments().getInt("PAYER_ID")
        groupId = requireArguments().getInt("GROUP_ID")
        maxAmount = requireArguments().getDouble("MAX_AMOUNT")
        payerName = requireArguments().getString("PAYER_NAME") ?: ""

        binding.tvTitle.text = "Pay $payerName"
        binding.tvOutstanding.text = "Outstanding: RM %.2f".format(maxAmount)
        binding.tvHint.text = "Max: RM %.2f".format(maxAmount)
        binding.etAmount.setText(String.format("%.2f", maxAmount))

        binding.etAmount.filters = arrayOf(InputFilter { source, start, end, dest, dstart, dend ->
            val newText =
                dest.toString().substring(0, dstart) +
                        source.toString().substring(start, end) +
                        dest.toString().substring(dend)

            val regex = Regex("^\\d*(\\.\\d{0,2})?$")

            if (newText.isEmpty() || regex.matches(newText)) {
                null
            } else {
                ""
            }
        })

        binding.btnCancel.setOnClickListener {
            dismiss()
        }

        binding.btnSubmit.setOnClickListener {
            submitPayment()
        }
    }

    private fun submitPayment() {
        val input = binding.etAmount.text.toString().trim()
        val amount = input.toDoubleOrNull()

        if (amount == null || amount <= 0) {
            binding.etAmount.error = "Enter a valid amount"
            return
        }

        if (amount > maxAmount + 0.005) {
            binding.etAmount.error = "Maximum allowed is RM %.2f".format(maxAmount)
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            // Check existing pending payment
            val pendingCountResult = settlementRepository.countPendingBetweenUsers(
                debtorId, payerId, groupId
            )

            when (pendingCountResult) {
                is SupabaseResult.Success -> {
                    // Check logic removed for now to allow multiple payments if desired, or keep it. 
                    // Let's rely on the user's previous preference which seemed to be fast payment.
                    
                    // Create settlement
                    val settlement = Settlement(
                        group_id = groupId,
                        expense_id = null, // General payment
                        sender_user_id = debtorId,
                        receiver_user_id = payerId,
                        amount = amount,
                        status = "PENDING", 
                        created_at = System.currentTimeMillis()
                    )

                    val insertResult = settlementRepository.insertSettlement(settlement)

                    requireActivity().runOnUiThread {
                        when (insertResult) {
                            is SupabaseResult.Success -> {
                                Toast.makeText(
                                    requireContext(),
                                    "Payment sent for approval!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onPaymentSuccess?.invoke()
                                dismiss()
                            }
                            is SupabaseResult.Error -> {
                                Toast.makeText(
                                    requireContext(),
                                    "Failed to submit payment: ${insertResult.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
                is SupabaseResult.Error -> {
                    requireActivity().runOnUiThread {
                        Toast.makeText(
                            requireContext(),
                            "Failed to check pending payments",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }
}