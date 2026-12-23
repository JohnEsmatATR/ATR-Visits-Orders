package com.akhnaton.foodvisits.ui.home.promoter

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.akhnaton.foodvisits.R
import com.akhnaton.foodvisits.data.model.checkInGPS.CheckInGPSReq
import com.akhnaton.foodvisits.data.statusValue.promoter2.PromoterIntent
import com.akhnaton.foodvisits.data.statusValue.promoter2.PromoterStatus
import com.akhnaton.foodvisits.databinding.FragmentUploadPhotosBinding
import com.akhnaton.foodvisits.shared.DialogUtils
import com.akhnaton.foodvisits.shared.SharedPreferencesHelper
import com.akhnaton.foodvisits.ui.auth.LoginActivity2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

class UploadPhotosFragment : Fragment() {

    companion object {
        private const val TAG = "UploadPhotosFragment"
    }

    private lateinit var binding: FragmentUploadPhotosBinding
    private val selectedImages = mutableListOf<Uri>()
    private lateinit var selectedImagesAdapter: SelectedImagesAdapter
    //  private lateinit var dialog: AlertDialog

    private var hasRetriedAfterRefresh = false

    private val viewModel: PromoterViewModel by viewModels()

    var checkIn: String = ""
    var currentTime: String = ""
    lateinit var checkInReq: CheckInGPSReq
    private val galleryPicker =
        registerForActivityResult(
            ActivityResultContracts.GetMultipleContents()
        ) { uris ->
            if (uris.isNotEmpty()) {
                selectedImages.addAll(uris)
                selectedImagesAdapter.setImages(selectedImages)
                updateImagesUI()
            }
        }

    private var cameraImageUri: Uri? = null

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->
            if (success) {
                cameraImageUri?.let { uri ->
                    selectedImages.add(uri)
                    selectedImagesAdapter.setImages(selectedImages)
                    updateImagesUI()
                }
            }
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                openCamera()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = DataBindingUtil.inflate(
            layoutInflater, R.layout.fragment_upload_photos, container, false
        )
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

//        dialog = ProgressDialogHelper().showAlertProgress(requireContext(), "Loading..")
//        dialog.dismiss()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                v.paddingLeft,
                systemBars.top,
                v.paddingRight,
                systemBars.bottom
            )
            insets
        }

        setupViews()
        observeStatus()
    }

    private fun observeStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.status.collect { status ->
                    when (status) {
                        is PromoterStatus.Idle -> {
                            binding.progressLoading.visibility = View.GONE
                        }

                        is PromoterStatus.Loading -> {
                            binding.progressLoading.visibility = View.VISIBLE
                        }

                        is PromoterStatus.UploadImages -> {
                            binding.progressLoading.visibility = View.GONE
                            handleResponse(
                                code = status.response.status ?: -1,
                                message = "",
                                retry = { uploadImages() }
                            ) {
                                Toast.makeText(
                                    requireContext(),
                                    "تم رفع الصور بنجاح",
                                    Toast.LENGTH_SHORT
                                ).show()
                                viewModel.resetStatus()

                                // Refresh visit time before returning.
                                checkIn()
                            }
                        }

                        is PromoterStatus.RefreshToken -> {
                            binding.progressLoading.visibility = View.GONE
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
                                viewModel.resetStatus()
                                uploadImages()
                            } else {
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
                                onOk = { }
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
                    viewModel.resetStatus()
                    showSessionExpired(message)
                } else {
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

    private fun setupViews() {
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

        binding.btnAddMore.setOnClickListener {
            showImageSourceDialog()
        }

        binding.cardUpload.setOnClickListener {
            showImageSourceDialog()
        }

        binding.tvUpload.setOnClickListener {
            showImageSourceDialog()
        }

        binding.ivUpload.setOnClickListener {
            showImageSourceDialog()
        }

        binding.btnUpload.setOnClickListener {
            Log.d(TAG, "uploadImages called, images count = ${selectedImages.size}")
            uploadImages()
        }

        setupImagesRecycler()
        updateImagesUI()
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

    private fun setupImagesRecycler() {
        selectedImagesAdapter = SelectedImagesAdapter(
            onRemoveClick = { imagePosition ->
                if (imagePosition in selectedImages.indices) {
                    selectedImages.removeAt(imagePosition)
                    selectedImagesAdapter.setImages(selectedImages)
                    updateImagesUI()
                }
            }
        )

        binding.recyclerImages.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = selectedImagesAdapter
            clipToPadding = false
        }
    }

    private fun updateImagesUI() {
        val count = selectedImages.size
        val hasImages = count > 0

        binding.btnAddMore.visibility = if (hasImages) View.VISIBLE else View.GONE
        binding.cardUpload.visibility = if (hasImages) View.GONE else View.VISIBLE
        binding.recyclerImages.visibility = if (hasImages) View.VISIBLE else View.GONE

        binding.tvDescription.text =
            if (hasImages) {
                when (count) {
                    1 -> "تم اختيار صورة واحدة"
                    2 -> "تم اختيار صورتين"
                    else -> "تم اختيار $count صور"
                }
            } else {
                "يرجى إضافة الصور المطلوبة للمخزون"
            }

        binding.btnUpload.isEnabled = hasImages

        binding.btnUpload.backgroundTintList =
            if (hasImages) {
                ContextCompat.getColorStateList(requireContext(), R.color.orange)
            } else {
                ContextCompat.getColorStateList(requireContext(), R.color.gray)
            }
    }

    private fun openGallery() {
        galleryPicker.launch("image/*")
    }

    private fun uploadImages() {
        fun String.toBody(): RequestBody = this.toRequestBody("text/plain".toMediaTypeOrNull())

        if (selectedImages.isEmpty()) {
            Toast.makeText(requireContext(), "من فضلك اختر صور أولاً", Toast.LENGTH_SHORT).show()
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

        val creationDate = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.ENGLISH).format(Date())

        val images = selectedImages.toList()

        lifecycleScope.launch {
            val imageParts: Array<MultipartBody.Part?> = withContext(Dispatchers.IO) {
                Array(images.size) { i -> uriToMultipart(images[i], i) }
            }
            viewModel.promoterIntent.send(
                PromoterIntent.UploadImages(
                    image = imageParts,
                    customer_code = customerCode.toBody(),
                    party_site_id = partySiteId.toBody()
                )
            )
        }
    }

    private fun uriToMultipart(uri: Uri, index: Int): MultipartBody.Part? {
        val file = compressImage(requireContext(), uri) ?: return null
        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("image[$index]", file.name, requestFile)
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

    private fun createImageUri(): Uri {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

        val imageFile = File.createTempFile(
            "IMG_${timeStamp}_",
            ".jpg",
            requireContext().cacheDir
        )

        return FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            imageFile
        )
    }

    private fun openCamera() {
        cameraImageUri = createImageUri()
        cameraLauncher.launch(cameraImageUri)
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("المعرض", "الكاميرا")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("اختيار الصور")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openGallery()
                    1 -> checkCameraPermission()
                }
            }
            .show()
    }

    private fun checkCameraPermission() {
        if (
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            openCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        //if (::dialog.isInitialized) dialog.dismiss()
    }

}