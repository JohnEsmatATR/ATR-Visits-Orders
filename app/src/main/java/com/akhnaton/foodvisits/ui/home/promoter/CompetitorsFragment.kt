package com.akhnaton.foodvisits.ui.home.promoter

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.activity.OnBackPressedCallback
import com.akhnaton.foodvisits.data.model.promoter.CompetitorList
import com.akhnaton.foodvisits.data.model.promoter.GetCompetitor
import com.akhnaton.foodvisits.data.model.promoter.GetCompetitorTypes
import com.akhnaton.foodvisits.data.model.promoter.GetPromotionTypes
import com.akhnaton.foodvisits.data.statusValue.promoter2.PromoterStatus
import com.akhnaton.foodvisits.data.statusValue.promoter2.PromoterIntent
import com.akhnaton.foodvisits.databinding.FragmentCompetitorsBinding
import com.akhnaton.foodvisits.data.model.checkInGPS.CheckInGPSReq
import com.akhnaton.foodvisits.shared.DialogUtils
import com.akhnaton.foodvisits.shared.SharedPreferencesHelper
import com.akhnaton.foodvisits.ui.auth.LoginActivity2
import com.akhnaton.foodvisits.ui.home.visits.promoters.promoterCompetitorsActivity.PromoterCompetitorsViewModel
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.gson.Gson
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.akhnaton.foodvisits.BuildConfig

class CompetitorFragment : Fragment() {

    companion object {
        private const val TAG = "CompetitorFragment"
    }

    private var promotionTypesList: List<GetPromotionTypes> = emptyList()
    private var competitorsList: List<GetCompetitor> = emptyList()
    private var competitorTypesList: List<GetCompetitorTypes> = emptyList()
    private var itemSizesList: List<PromoterIntent.GetItemSizes> = emptyList()

    private val promotionCheckBoxes = mutableListOf<Pair<CheckBox, GetPromotionTypes>>()

    private var _binding: FragmentCompetitorsBinding? = null
    private val binding get() = _binding!!

    private lateinit var imagesAdapter: SelectedImagesAdapter

    private val viewModel: PromoterViewModel by viewModels()

    private var selectedCompetitorId: String? = null
    private var selectedTypeId: String? = null

    private var pendingRetry: (() -> Unit)? = null
    private var hasRetriedAfterRefresh = false
    //   private lateinit var dialog: AlertDialog

    private val versionName = BuildConfig.VERSION_NAME

    lateinit var checkInReq: CheckInGPSReq
    var checkIn: String = ""
    var currentTime: String = ""
    private val pickImagesLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imagesAdapter.setImages(listOf(uri))
            updateImagesVisibility()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCompetitorsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        super.onViewCreated(view, savedInstanceState)

        checkIn = arguments?.getString("checkIn").orEmpty()
        currentTime = arguments?.getString("currentTime").orEmpty()
        checkInReq = Gson().fromJson(
            arguments?.getString("checkInReq").orEmpty(),
            CheckInGPSReq::class.java
        )

        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    checkIn()
                }
            }
        )

        binding.btnBack.setOnClickListener {
            checkIn()
        }

//        dialog = ProgressDialogHelper().showAlertProgress(requireContext(), "Loading..")
//        dialog.hide()

        handleTopBottomKeyboard()
        setupImagesRecyclerView()
        observeStatus()

        binding.btnAddImages.setOnClickListener {
            pickImagesLauncher.launch("image/*")
        }

        getCompetitorList()

        binding.btnSave.setOnClickListener {
            onSaveClicked()
        }
        binding.tvOfferDate.setOnClickListener {
            showOfferDatePicker()
        }

        binding.layoutOfferDate.setEndIconOnClickListener {
            showOfferDatePicker()
        }
    }

    private fun checkIn() {
        Log.d("WHATcheckIn", checkIn.toString())
        lifecycleScope.launch {
            viewModel.promoterIntent.send(
                PromoterIntent.CheckIn(
                    checkInReq
                )
            )
        }
    }

    private fun handleTopBottomKeyboard() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            val imeInsets = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                maxOf(
                    imeInsets.bottom,
                    systemBars.bottom
                )
            )
            insets
        }
    }


    private fun getCompetitorList() {
        viewModel.promoterIntent.trySend(
            PromoterIntent.GetCompetitorList(appVersion = 1.0)
        )
    }

    private fun setupImagesRecyclerView() {
        imagesAdapter = SelectedImagesAdapter(
            onRemoveClick = { position ->
                val currentImages = imagesAdapter.getImages().toMutableList()
                currentImages.removeAt(position)
                imagesAdapter.setImages(currentImages)
                updateImagesVisibility()
            }
        )

        binding.rvImages.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false
        )
        binding.rvImages.adapter = imagesAdapter
    }

    private fun updateImagesVisibility() {
        val hasImages = imagesAdapter.getImages().isNotEmpty()
        binding.btnAddImages.visibility = if (hasImages) View.GONE else View.VISIBLE
        binding.rvImages.visibility = if (hasImages) View.VISIBLE else View.GONE
    }

    private fun setupPromotionTypeCheckboxes(items: List<GetPromotionTypes>) {
        val container = binding.llPromotionTypesContainer
        container.removeAllViews()
        promotionCheckBoxes.clear()

        val rowSpacingPx = (8 * resources.displayMetrics.density).toInt()
        var index = 0

        while (index < items.size) {
            val rowLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (index > 0) topMargin = rowSpacingPx }
            }

            for (offset in 0 until 2) {
                val itemIndex = index + offset
                if (itemIndex >= items.size) {
                    rowLayout.addView(View(requireContext()), LinearLayout.LayoutParams(0, 0, 1f))
                    continue
                }
                val item = items[itemIndex]
                val checkBox = CheckBox(requireContext()).apply {
                    text = item.name.trim()
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    )
                }
                promotionCheckBoxes.add(checkBox to item)
                rowLayout.addView(checkBox)
            }

            container.addView(rowLayout)
            index += 2
        }
    }

    private fun setupItemSizesDropdown(items: List<PromoterIntent.GetItemSizes>) {
        val sizeNames = items.map { it.size_name }
        binding.actvUnitSize.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, sizeNames)
        )
    }

    private fun sendRefreshToken() {
        lifecycleScope.launch {
            viewModel.promoterIntent.send(
                PromoterIntent.RefreshToken(
                    SharedPreferencesHelper.getInstance().getEmployeeId(),
                    SharedPreferencesHelper.getInstance().getUserToken()
                )
            )
        }
    }

    private fun handleResponse(
        code: Int,
        message: String,
        retry: () -> Unit,
        onSuccess: () -> Unit
    ) {
        Log.d(TAG, "response code=$code message=$message retried=$hasRetriedAfterRefresh")
        when (code) {
            200 -> {
                hasRetriedAfterRefresh = false
                onSuccess()
            }

            401 -> {
                if (hasRetriedAfterRefresh) {
                    hasRetriedAfterRefresh = false
                    pendingRetry = null
                    viewModel.resetStatus()
                    showSessionExpired(message)
                } else {
                    pendingRetry = retry
                    sendRefreshToken()
                }
            }

            else -> {
                hasRetriedAfterRefresh = false
                viewModel.resetStatus()
                DialogUtils.showResultDialog(
                    context = requireContext(),
                    message = message,
                    isSuccess = false,
                    showOkButton = true,
                )
            }
        }
    }

    private fun showSessionExpired(message: String) {
        DialogUtils.showResultDialog(
            context = requireContext(),
            message = message,
            isSuccess = false,
            showOkButton = true,
            onOk = {
                SharedPreferencesHelper.getInstance().logOut()
                startActivity(Intent(requireContext(), LoginActivity2::class.java))
                requireActivity().finishAffinity()
            }
        )
    }

    private fun observeStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.status.collect { status ->
                    when (status) {
                        is PromoterStatus.Loading -> {
                            binding.progressLoading.visibility = View.VISIBLE
                        }

                        is PromoterStatus.GetCompetitorList -> {
                            binding.progressLoading.visibility = View.GONE
                            handleResponse(
                                code = status.data.status,
                                message = "",
                                retry = { getCompetitorList() }
                            ) {
                                val data = Gson().fromJson(
                                    status.data.data,
                                    CompetitorList::class.java
                                )

                                competitorTypesList = data?.get_competitor_types ?: emptyList()
                                competitorsList = data?.get_competitor ?: emptyList()
                                promotionTypesList = data?.get_promotion_types ?: emptyList()
                                itemSizesList = data?.get_item_sizes ?: emptyList()

                                setupPromotionTypeCheckboxes(promotionTypesList)
                                setupItemSizesDropdown(itemSizesList)

                                val types = competitorTypesList.map { it.type_name }
                                val companies = competitorsList.map { it.competitor_name }

                                binding.actvCategory.setAdapter(
                                    ArrayAdapter(
                                        requireContext(),
                                        android.R.layout.simple_list_item_1,
                                        types
                                    )
                                )
                                binding.actvCategory.setOnItemClickListener { _, _, position, _ ->
                                    selectedTypeId = competitorTypesList[position].id
                                }

                                binding.actvCompany.setAdapter(
                                    ArrayAdapter(
                                        requireContext(),
                                        android.R.layout.simple_list_item_1,
                                        companies
                                    )
                                )
                                binding.actvCompany.setOnItemClickListener { _, _, position, _ ->
                                    selectedCompetitorId = competitorsList[position].id
                                }

                                viewModel.resetStatus()
                            }
                        }

                        is PromoterStatus.SendCompetitors -> {
                            binding.progressLoading.visibility = View.GONE
                            handleResponse(
                                code = status.response.status ?: -1,
                                message = "",
                                retry = { onSaveClicked() }
                            ) {
                                Toast.makeText(
                                    requireContext(),
                                    "تم حفظ المنافس بنجاح",
                                    Toast.LENGTH_SHORT
                                ).show()

                                viewModel.resetStatus()

                                // Refresh visit time before returning.
                                checkIn()
                            }
                        }

                        is PromoterStatus.RefreshToken -> {
                            binding.progressLoading.visibility = View.GONE
                            Log.d(
                                TAG,
                                "refreshToken status=${status.data.status} message=${status.data.message}"
                            )
                            if (status.data.status == 200) {
                                val tokenData = Gson().fromJson(
                                    status.data.data,
                                    com.akhnaton.foodvisits.data.model.refreshToken.Data::class.java
                                )
                                SharedPreferencesHelper.getInstance().saveUserToken(tokenData.TOKEN)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeOrder(tokenData.ALLOWED_TO_MAKE_ORDER)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeReturn(tokenData.ALLOWED_TO_MAKE_RETURN)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeVisit(tokenData.ALLOWED_TO_MAKE_VISIT)
                                hasRetriedAfterRefresh = true
                                val retry = pendingRetry
                                pendingRetry = null
                                viewModel.resetStatus()
                                retry?.invoke()
                            } else {
                                pendingRetry = null
                                hasRetriedAfterRefresh = false
                                viewModel.resetStatus()
                                showSessionExpired(status.data.message)
                            }
                        }

                        is PromoterStatus.CheckIn -> {
                            binding.progressLoading.visibility = View.GONE
                            if (status.data.status == 200) {
                                val data = Gson().fromJson(
                                    status.data.data,
                                    com.akhnaton.foodvisits.data.model.checkInGPS.Data::class.java
                                )

                                Log.d("CHECK_IN_API", "Raw response: ${status.data.data}")

                                Log.d("CHECK_IN_API", "checkIn: ${data.check_in}")
                                Log.d("CHECK_IN_API", "currentTime: ${data.current_time}")

                                if (
                                    data.check_in.isNullOrBlank() ||
                                    data.current_time.isNullOrBlank()
                                ) {

                                    Log.e("CHECK_IN_API", "API returned empty date values")

                                    return@collect
                                }

                                val navController = findNavController()

                                val previousBackStackEntry =
                                    navController.previousBackStackEntry
                                        ?: return@collect

                                // Send both values together.
                                val result = Bundle().apply {

                                    putString("checkIn", data.check_in)

                                    putString("currentTime", data.current_time)
                                }

                                previousBackStackEntry.savedStateHandle.set(
                                    "checkInResult",
                                    result
                                )

                                Log.d(
                                    "CHECK_IN_API",
                                    "Returning result: ${result.getString("checkIn")} | ${result.getString("currentTime")}"
                                )

                                // Return to GpsVisitFragment.
                                navController.popBackStack()

                            } else if (status.data.status == 401) {
                                lifecycleScope.launch {
                                    viewModel.promoterIntent.send(
                                        PromoterIntent.RefreshToken(
                                            SharedPreferencesHelper.getInstance().getEmployeeId(),
                                            SharedPreferencesHelper.getInstance().getUserToken()
                                        )
                                    )
                                }
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = status.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
//                                    findNavController().popBackStack()
                                    }
                                )
                            }
                        }

                        is PromoterStatus.Error -> {
                            binding.progressLoading.visibility = View.GONE
                            DialogUtils.showResultDialog(
                                context = requireContext(),
                                message = status.error.toString(),
                                isSuccess = false,
                                showOkButton = true,
                                onOk = {
//                                findNavController().popBackStack()
                                }
                            )
                            Log.d(TAG, "observeStatus: ${status.error}")
                            viewModel.resetStatus()
                        }

                        else -> {
                            binding.progressLoading.visibility = View.GONE
                        }
                    }
                }
            }
        }
    }

    private fun showDialog(message: String) {
        DialogUtils.showResultDialog(
            context = requireContext(),
            message = message,
            isSuccess = false,
            showOkButton = true,
        )
    }

    private fun onSaveClicked() {

        if (binding.etProductName.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل اسم المنتج")
            return
        }

        if (binding.actvCategory.text.isNullOrBlank()) {
            showDialog("من فضلك اختر الفئة")
            return
        }

        if (binding.actvCompany.text.isNullOrBlank()) {
            showDialog("من فضلك اختر الشركة المنافسة")
            return
        }

        if (binding.etProductSize.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل حجم المنتج")
            return
        }

        if (binding.actvUnitSize.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل حجم الصنف")
            return
        }

        val selectedSizeId = itemSizesList
            .firstOrNull { it.size_name == binding.actvUnitSize.text.toString() }
            ?.id

        if (selectedSizeId == null) {
            showDialog("من فضلك اختر الوحدة")
            return
        }

        if (binding.etPriceBefore.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل السعر قبل الخصم")
            return
        }

        if (binding.etPriceAfter.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل السعر بعد الخصم")
            return
        }

        if (binding.etDiscount.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل نسبة الخصم")
            return
        }

        if (binding.etDiscount.text.isNullOrBlank()) {
            showDialog("من فضلك ادخل نسبة الخصم")
            return
        }

        if (offerDateForApi.isBlank()) {
            showDialog("من فضلك اختر تاريخ العرض")
            return
        }

//        if (selectedTypeId == null || selectedCompetitorId == null) {
//            Toast.makeText(
//                requireContext(),
//                "من فضلك اختر الفئة والشركة المنافسة",
//                Toast.LENGTH_SHORT
//            ).show()
//            return
//        }

        fun String.toBody(): RequestBody = this.toRequestBody("text/plain".toMediaTypeOrNull())

        val checkedIds = promotionCheckBoxes
            .filter { it.first.isChecked }
            .map { it.second.id }

        val promTypeJson = checkedIds.joinToString(",", "[", "]") { "{\"id\":\"$it\"}" }

        val imagePart = imagesAdapter.getImages()
            .firstOrNull()
            ?.let { uriToMultipart(it) }

        if (imagePart == null) {
            Toast.makeText(requireContext(), "من فضلك اختر صورة", Toast.LENGTH_SHORT).show()
            return
        }

        val apiToken = SharedPreferencesHelper.getInstance().getUserToken()
            ?: requireActivity().intent?.getStringExtra("token") ?: ""

        val employeeId = SharedPreferencesHelper.getInstance().getEmployeeId()
            ?: requireActivity().intent?.getStringExtra("employee_id") ?: ""

        val customerCode = arguments?.getString("customerCode")
            ?: requireActivity().intent?.getStringExtra("customer_code") ?: ""

        val partySiteId = arguments?.getString("customerPartySiteId")
            ?: requireActivity().intent?.getStringExtra("party_site") ?: ""

        val creationDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())

        //val combinedWeight = "${binding.etProductSize.text}${binding.actvUnitSize.text}"

        viewModel.promoterIntent.trySend(
            PromoterIntent.SendCompetitors(
                appVersion = versionName.toBody(),
                apiToken = apiToken.toBody(),
                image = imagePart,
                created_by = employeeId.toBody(),
                creation_date = creationDate.toBody(),
                party_site_id = partySiteId.toBody(),
                customer_code = customerCode.toBody(),
                product_id = "".toBody(),
                price = binding.etPriceBefore.text.toString().toBody(),
                price_after_disc = binding.etPriceAfter.text.toString().toBody(),
                product_name = binding.etProductName.text.toString().toBody(),
                weight = binding.etProductSize.text.toString().toBody(),
                product_size = selectedSizeId.toBody(),
                discount_rate = binding.etDiscount.text.toString().toBody(),
                prom_type = promTypeJson.toBody(),
                prom_date = offerDateForApi.toBody(),
                user_type = SharedPreferencesHelper.getInstance().getUserCategory().toBody(),
                // PromoterCompetitorCompress = binding.etProductSize.text.toString().toBody(),
                competitor_id = selectedCompetitorId!!.toBody(),
                type_id = selectedTypeId!!.toBody(),
            )
        )
    }

    private fun uriToMultipart(uri: Uri): MultipartBody.Part? {
        val file = compressImage(requireContext(), uri) ?: return null
        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("image", file.name, requestFile)
    }

    private fun compressImage(context: Context, uri: Uri): File? {
        val resolver = context.contentResolver

        val options = BitmapFactory.Options().apply {  inSampleSize = 2 }
        var bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
        }

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees != 0f) {
            val matrix = Matrix().apply { postRotate(degrees) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val file = File.createTempFile("bundle_img_", ".jpg", context.cacheDir)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 70, it) }
        return file
    }
    private var offerDateForApi: String = ""

    private fun showOfferDatePicker() {
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("اختر تاريخ العرض")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()

        datePicker.addOnPositiveButtonClickListener { selectionMillis ->
            val calendar = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            calendar.timeInMillis = selectionMillis

            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            offerDateForApi = sdf.format(calendar.time)

            binding.tvOfferDate.setText(offerDateForApi)
        }

        datePicker.show(childFragmentManager, "OFFER_DATE_PICKER")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pendingRetry = null
        _binding = null
    }
}