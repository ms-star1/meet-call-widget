package com.msstar.meetcallwidget.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.RadioButton
import androidx.annotation.StringRes
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.CallType
import com.msstar.meetcallwidget.data.ContactItem
import com.msstar.meetcallwidget.data.PhoneEntry
import com.msstar.meetcallwidget.data.WidgetConfig
import com.msstar.meetcallwidget.databinding.BottomSheetContactBinding
import com.msstar.meetcallwidget.meet.MeetCallLauncher

object ContactBottomSheet {

    fun show(
        context: Context,
        contact: ContactItem,
        initialCallType: CallType,
        @StringRes confirmButtonTextRes: Int,
        onConfirm: (WidgetConfig) -> Unit
    ) {
        val dialog = BottomSheetDialog(context)
        val binding = BottomSheetContactBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        var selectedPhone: PhoneEntry = contact.phoneNumbers.first()
        var selectedCallType: CallType = initialCallType

        binding.tvSheetName.text = contact.displayName
        binding.tvSheetPhone.text = selectedPhone.number
        binding.ivSheetAvatar.setImageBitmap(
            AvatarRenderer.renderCircularAvatar(
                context = context,
                displayName = contact.displayName,
                photoUri = contact.photoUri,
                sizePx = 144
            )
        )

        if (contact.phoneNumbers.size > 1) {
            binding.tvPhoneSelectorLabel.visibility = View.VISIBLE
            binding.rgPhones.visibility = View.VISIBLE
            binding.rgPhones.removeAllViews()

            contact.phoneNumbers.forEachIndexed { index, phone ->
                val radio = RadioButton(context).apply {
                    id = View.generateViewId()
                    text = "${phone.number} (${phone.label})"
                    textSize = 14f
                    setPadding(8, 10, 8, 10)
                    tag = phone
                }
                binding.rgPhones.addView(radio)
                if (index == 0) {
                    binding.rgPhones.check(radio.id)
                }
            }

            binding.rgPhones.setOnCheckedChangeListener { group, checkedId ->
                val rb = group.findViewById<RadioButton>(checkedId)
                val phone = rb?.tag as? PhoneEntry
                if (phone != null) {
                    selectedPhone = phone
                    binding.tvSheetPhone.text = phone.number
                }
            }
        }

        val initialButtonId = if (initialCallType == CallType.AUDIO) {
            R.id.btn_sheet_audio
        } else {
            R.id.btn_sheet_video
        }
        binding.toggleSheetCallType.check(initialButtonId)
        binding.toggleSheetCallType.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                selectedCallType = if (checkedId == R.id.btn_sheet_audio) {
                    CallType.AUDIO
                } else {
                    CallType.VIDEO
                }
            }
        }

        fun buildCurrentConfig(): WidgetConfig = WidgetConfig(
            contactId = contact.contactId,
            lookupKey = contact.lookupKey,
            displayName = contact.displayName,
            phoneNumber = selectedPhone.number,
            normalizedNumber = selectedPhone.normalizedNumber,
            photoUri = contact.photoUri,
            callType = selectedCallType
        )

        binding.btnConfirmWidget.setText(confirmButtonTextRes)
        binding.btnConfirmWidget.setOnClickListener {
            val config = buildCurrentConfig()
            dialog.dismiss()
            onConfirm(config)
        }

        binding.btnTestCall.setOnClickListener {
            MeetCallLauncher.startMeetCall(context, buildCurrentConfig())
        }

        dialog.show()
    }
}
