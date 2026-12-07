package com.akhnaton.foodvisits.ui.home.visits2

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.location.Location
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import calculateTimeDifference
import com.akhnaton.foodvisits.R
import com.akhnaton.foodvisits.data.model.checkInGPS.CheckInGPSReq
import com.akhnaton.foodvisits.data.model.copyDayPlan.CopyDayPlanReq
import com.akhnaton.foodvisits.data.model.getSalesMan.SalesMan
import com.akhnaton.foodvisits.data.model.getVisitPlan.CustomerVisitPlan
import com.akhnaton.foodvisits.data.model.getVisitPlan.Data
import com.akhnaton.foodvisits.data.statusValue.visits2.Visits2Intent
import com.akhnaton.foodvisits.data.statusValue.visits2.Visits2Status
import com.akhnaton.foodvisits.databinding.FragmentVisits2Binding
import com.akhnaton.foodvisits.shared.DateUtils
import com.akhnaton.foodvisits.shared.DialogUtils
import com.akhnaton.foodvisits.shared.ProgressDialogHelper
import com.akhnaton.foodvisits.shared.SharedPreferencesHelper
import com.akhnaton.foodvisits.shared.convertDateToApiFormat
import com.akhnaton.foodvisits.shared.getDistanceFromCurrentLocation
import com.akhnaton.foodvisits.shared.location.DefaultLocationClient
import com.akhnaton.foodvisits.shared.location.GetLocationService
import com.akhnaton.foodvisits.shared.location.RequestPermission
import com.akhnaton.foodvisits.shared.openLocationInMap
import com.akhnaton.foodvisits.ui.auth.LoginActivity2
import com.akhnaton.foodvisits.ui.home.MainActivity
import com.akhnaton.foodvisits.ui.home.visits.VisitsViewModelFactory
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import kotlinx.coroutines.launch
import kotlin.getValue
import kotlin.toString

class VisitsFragment2 : Fragment() {

    companion object {
        private const val TAG = "VisitsFragment2"
    }

    //    private val viewModel: Visits2ViewModel by viewModels()
    private lateinit var viewModel: Visits2ViewModel
    private lateinit var binding: FragmentVisits2Binding
    private lateinit var dialog: AlertDialog
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    var customerLatitude: Double? = 0.0
    var customerLongitude: Double? = 0.0
    private var currentDistanceMeters: Float = 0f

    private var allCustomers = mutableListOf<CustomerVisitPlan>()
    private var allReps = mutableListOf<SalesMan>()

    private var selectedTab = 0
    private lateinit var clickedVisit: CustomerVisitPlan
    private var isStartVisitDialogShowsUp = false
    private lateinit var checkInReq: CheckInGPSReq

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupKeyboardInsets()

        dialog = ProgressDialogHelper().showAlertProgress(requireContext(), "Loading..")
        dialog.hide()

        viewModel = ViewModelProvider(
            this,
            Visits2ViewModelFactory(requireContext())
        )[Visits2ViewModel::class.java]

        Log.d("WHAT", SharedPreferencesHelper.getInstance().isAllowedToMakeVisit().toString())
        if (SharedPreferencesHelper.getInstance().isAllowedToMakeVisit()) {
            binding.layoutVisits.visibility = View.VISIBLE
            binding.layoutNotAllowedToMakeVisits.visibility = View.GONE

            setupTabs()
            loadVisitPlan()
            fetchData()
        } else {
            binding.layoutVisits.visibility = View.GONE
            binding.layoutNotAllowedToMakeVisits.visibility = View.VISIBLE
        }

        //MainActivity.binding.navView2.visibility = View.VISIBLE

        isStartVisitDialogShowsUp = false

//        binding.tvDay.setText(DateUtils.getTodayDayName())
//        binding.tvDate.setText(DateUtils.getTodayDate())

        checkInReq = CheckInGPSReq(
            insert = 0,
            start_latitude = "",
            start_longitude = "",
            ord_type = "",
            party_site_id = "",
            phone_visit = "0",
        )
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        fusedLocationClient.lastLocation.addOnSuccessListener { currentLocation: Location? ->
            if (currentLocation != null && customerLatitude != null && customerLongitude != null) {
                val distanceKm = getDistanceFromCurrentLocation(
                    currentLocation = currentLocation,
                    targetLat = customerLatitude!!,
                    targetLng = customerLongitude!!
                )

                val results = FloatArray(1)

                Location.distanceBetween(
                    currentLocation.latitude,
                    currentLocation.longitude,
                    customerLatitude!!,
                    customerLongitude!!,
                    results
                )

                currentDistanceMeters = results[0]
                Log.d(
                    "Distance", "%.2f KM".format(distanceKm)
                )
            }
        }

        clickedVisit = CustomerVisitPlan(
            customer_address = "",
            customer_code = "",
            customer_latitude = 0.0,
            customer_line_id = "",
            customer_longitude = 0.0,
            customer_name = "",
            customer_order_type = "",
            customer_party_site_id = "",
            customer_type = "",
            date_of_visit = "",
            valid_gps_range = 0,
            visit_detail_id = "",
            visit_with_user_id = "",
            visit_with_name = "",
            is_visited_today = false
        )

//        if (SharedPreferencesHelper.getInstance().isAllowedToApproveVisit()) {
//            binding.btnCopyVisits.visibility = View.VISIBLE
//        } else {
//            binding.btnCopyVisits.visibility = View.GONE
//        }

        binding.btnCopyVisits.setOnClickListener {
//            if (allReps.isEmpty()) {
//                getSalesMan()
//            } else {
//                showScheduleBottomSheet()
//            }
            findNavController().navigate(R.id.toVisitPlan)
        }

        binding.swipeRefresh.setColorSchemeColors(
            ContextCompat.getColor(requireContext(), R.color.colorPrimary)
        )

        binding.swipeRefresh.setOnRefreshListener {
            binding.etSearch.text?.clear()
            loadVisitPlan()
        }

        binding.etSearch.addTextChangedListener {
            filterCustomers(
                it.toString().trim()
            )
        }

    }

    private fun setupTabs() {
        binding.tabLayout.getTabAt(0)?.text = "الكل (${allCustomers.size})"
        binding.tabLayout.getTabAt(1)?.text = "تمت (${
            allCustomers.filter { it.is_visited_today }.toMutableList().size
        })"
        binding.tabLayout.getTabAt(2)?.text = "بإنتظار الزيارة (${
            allCustomers.filter { !it.is_visited_today }
                .toMutableList().size
        })"

        binding.tabLayout.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {

                override fun onTabSelected(tab: TabLayout.Tab) {

                    selectedTab = tab.position

                    filterCustomers(
                        binding.etSearch.text
                            .toString()
                            .trim()
                    )
                }

                override fun onTabUnselected(tab: TabLayout.Tab) {}

                override fun onTabReselected(tab: TabLayout.Tab) {

                    selectedTab = tab.position

                    filterCustomers(
                        binding.etSearch.text
                            .toString()
                            .trim()
                    )
                }
            }
        )
    }

    private fun showScheduleBottomSheet() {
        val tag = "schedule"

        if (parentFragmentManager.isStateSaved) return

        if (parentFragmentManager.findFragmentByTag(tag) != null)
            return

//        binding.btnCopyVisits.isEnabled = true

        ScheduleBottomSheet(
            employees = allReps,
            listener = object : ScheduleBottomSheet.Listener {
                override fun onConfirm(
                    employee: SalesMan,
                    date: String,
                    targetDate: String,
                ) {

                    val copyDayPlanReq = CopyDayPlanReq(
                        convertDateToApiFormat(date),
                        convertDateToApiFormat(targetDate),
                        employee.PERSON_ID.toInt(),
                    )

                    lifecycleScope.launch {
                        viewModel.visitsIntent.send(
                            Visits2Intent.CopyDayPlan(copyDayPlanReq)
                        )
                    }
                }
            }
        ).show(parentFragmentManager, tag)
    }

    private fun filterCustomers(keyword: String) {

        val filteredList = allCustomers.filter { customer ->

            // Tab filter
            val matchesTab = when (selectedTab) {

                0 -> true

                1 -> customer.is_visited_today

                2 -> !customer.is_visited_today

                else -> true
            }

            // Search filter
            val matchesSearch =
                keyword.isBlank() ||
                        customer.customer_name.contains(keyword, true) ||
                        customer.customer_code.contains(keyword, true) ||
                        customer.customer_address.contains(keyword, true) ||
                        (customer.visit_with_name ?: "").contains(keyword, true)

            // Customer must match BOTH filters
            matchesTab && matchesSearch
        }.toMutableList()

        if (filteredList.isEmpty()) {
            binding.rv.visibility = View.GONE
            binding.llZeroState.visibility = View.VISIBLE
        } else {
            binding.rv.visibility = View.VISIBLE
            binding.llZeroState.visibility = View.GONE
        }

        setRecycler(filteredList)
    }

    private fun loadVisitPlan() {
        lifecycleScope.launch {
            viewModel.visitsIntent.send(
                Visits2Intent.GetVisitPlan
            )
        }
    }

    private fun getSalesMan() {
//        binding.btnCopyVisits.isEnabled = false
        lifecycleScope.launch {
            viewModel.visitsIntent.send(
                Visits2Intent.GetSalesMan
            )
        }
    }

    private fun fetchData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.status.collect {
                    when (it) {
                        is Visits2Status.Idle -> {}
                        is Visits2Status.Loading -> {
                            if (!binding.swipeRefresh.isRefreshing) {
                                dialog.show()
                            }
                        }

                        is Visits2Status.GetVisitPlan -> {
                            dialog.dismiss()
                            binding.swipeRefresh.isRefreshing = false
                            if (it.data.status == 200) {
                                binding.tvDate.setText(DateUtils.getTodayDate())
                                val data =
                                    Gson().fromJson(
                                        it.data.data,
                                        Data::class.java
                                    )
                                binding.tvVisitsCount.setText("عدد الزيارات: ${data.customer_visit_plan.size} زيارة")
                                binding.tvDay.setText(data.day)
                                binding.tvDate.setText(data.date)
                                allCustomers.clear()
                                allCustomers = data.customer_visit_plan.toMutableList()
                                filterCustomers(
                                    binding.etSearch.text.toString().trim()
                                )
//                                setRecycler(allCustomers)
                                setupTabs()
                            } else if (it.data.status == 401) {
                                lifecycleScope.launch {
                                    viewModel.visitsIntent.send(
                                        Visits2Intent.RefreshToken(
                                            SharedPreferencesHelper.getInstance().getEmployeeId(),
                                            SharedPreferencesHelper.getInstance().getUserToken()
                                        )
                                    )
                                }
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = it.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
//                                    findNavController().popBackStack()
                                    }
                                )
                            }
                        }

                        is Visits2Status.GetSalesMan -> {
                            dialog.dismiss()
                            binding.swipeRefresh.isRefreshing = false
//                            binding.btnCopyVisits.isEnabled = true
                            if (it.data.status == 200) {
                                val data =
                                    Gson().fromJson(
                                        it.data.data,
                                        com.akhnaton.foodvisits.data.model.getSalesMan.Data::class.java
                                    )
                                allReps = data.salesMan.toMutableList()
                                showScheduleBottomSheet()
                            } else if (it.data.status == 401) {
                                lifecycleScope.launch {
                                    viewModel.visitsIntent.send(
                                        Visits2Intent.RefreshToken(
                                            SharedPreferencesHelper.getInstance().getEmployeeId(),
                                            SharedPreferencesHelper.getInstance().getUserToken()
                                        )
                                    )
                                }
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = it.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
//                                    findNavController().popBackStack()
                                    }
                                )
                            }
                        }

                        is Visits2Status.CopyDayPlan -> {
                            dialog.dismiss()
                            binding.swipeRefresh.isRefreshing = false
                            if (it.data.status == 200) {
                                val data =
                                    Gson().fromJson(
                                        it.data.data,
                                        com.akhnaton.foodvisits.data.model.copyDayPlan.Data::class.java
                                    )
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = "نسخ: ${data.copied}, تخطي: ${data.skipped}",
                                    isSuccess = true,
                                    showOkButton = true,
                                    onOk = {
                                        loadVisitPlan()
//                                    findNavController().popBackStack()
//                                        binding.swipeRefresh.isRefreshing = true
//                                    findNavController().navigate(
//                                        R.id.toHome,
//                                        null,
//                                        androidx.navigation.NavOptions.Builder().setPopUpTo(
//                                            findNavController().graph.startDestinationId,
//                                            true
//                                        ).build()
//                                    )
                                    }
                                )
                            } else if (it.data.status == 401) {
                                lifecycleScope.launch {
                                    viewModel.visitsIntent.send(
                                        Visits2Intent.RefreshToken(
                                            SharedPreferencesHelper.getInstance().getEmployeeId(),
                                            SharedPreferencesHelper.getInstance().getUserToken()
                                        )
                                    )
                                }
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = it.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
//                                    findNavController().popBackStack()
                                    }
                                )
                            }
                        }

                        is Visits2Status.CheckIn -> {
                            dialog.dismiss()
                            binding.swipeRefresh.isRefreshing = false
                            if (it.data.status == 200) {
                                val data =
                                    Gson().fromJson(
                                        it.data.data,
                                        com.akhnaton.foodvisits.data.model.checkInGPS.Data::class.java
                                    )
                                Log.d("WHAT", "onClick: $clickedVisit")

                                if (data.check_in != null) {
                                    navigateToGpsVisit(
                                        clickedVisit, data.check_in.toString(),
                                        data.current_time,
                                        checkInReq = checkInReq
                                    )
                                } else {
                                    if (!isStartVisitDialogShowsUp) {
                                        isStartVisitDialogShowsUp = true
                                        Log.d(
                                            "StartVisitDialogShowsUp",
                                            isStartVisitDialogShowsUp.toString()
                                        )
                                        DialogUtils.showResultDialog(
                                            context = requireContext(),
                                            message = "هل تريد بدء الزيارة ؟",
                                            description = "سيبدأ حساب مدة الزيارة الآن مع ${clickedVisit.customer_name} ",
                                            isSuccess = true,
                                            isStartVisit = true,
                                            onStartVisit = {
                                                checkIn(1, clickedVisit)
                                            },
                                            onCancel = {
                                                isStartVisitDialogShowsUp = false
                                                Log.d(
                                                    "StartVisitDialogShowsUp",
                                                    isStartVisitDialogShowsUp.toString()
                                                )
                                            }
                                        )
                                    }
                                }
                            } else if (it.data.status == 401) {
                                lifecycleScope.launch {
                                    viewModel.visitsIntent.send(
                                        Visits2Intent.RefreshToken(
                                            SharedPreferencesHelper.getInstance().getEmployeeId(),
                                            SharedPreferencesHelper.getInstance().getUserToken()
                                        )
                                    )
                                }
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = it.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
//                                    findNavController().popBackStack()
                                    }
                                )
                            }
                        }

                        is Visits2Status.RefreshToken -> {
                            dialog.hide()
                            binding.swipeRefresh.isRefreshing = false
                            if (it.data.status == 200) {
                                Log.d("WHATRefreshToken", "${it.data.message}")
                                val data =
                                    Gson().fromJson(
                                        it.data.data,
                                        com.akhnaton.foodvisits.data.model.refreshToken.Data::class.java
                                    )
                                SharedPreferencesHelper.getInstance().saveUserToken(data.TOKEN)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeOrder(data.ALLOWED_TO_MAKE_ORDER)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeReturn(data.ALLOWED_TO_MAKE_RETURN)
                                SharedPreferencesHelper.getInstance()
                                    .saveAllowedToMakeVisit(data.ALLOWED_TO_MAKE_VISIT)
                                loadVisitPlan()
                            } else {
                                DialogUtils.showResultDialog(
                                    context = requireContext(),
                                    message = it.data.message,
                                    isSuccess = false,
                                    showOkButton = true,
                                    onOk = {
                                        SharedPreferencesHelper.getInstance()
                                            .logOut()
                                        startActivity(
                                            Intent(
                                                requireContext(),
                                                LoginActivity2::class.java
                                            )
                                        )
                                        requireActivity().finishAffinity()
                                    }
                                )
                            }
//                        binding.tryAgainButtons.root.visibility = View.GONE

                        }

                        is Visits2Status.Error -> {
                            Log.d(TAG, "fetchData: ${it.error}")
                            dialog.hide()
                            binding.swipeRefresh.isRefreshing = false

//                        binding.tryAgainButtons.root.visibility = View.VISIBLE
                        }

                        else -> {}
                    }
                }
            }
        }
    }

    private fun getCurrentLocationValue(): Location? {
        return viewModel.locationState.value
    }

    private fun checkIn(insert: Int, item: CustomerVisitPlan) {
        val currentLocation = getCurrentLocationValue()
        checkInReq = CheckInGPSReq(
            insert = insert,
            start_latitude = currentLocation?.latitude.toString(),
            start_longitude = currentLocation?.longitude.toString(),
            ord_type = item.customer_order_type,
            party_site_id = item.customer_party_site_id,
            phone_visit = "0",
        )
        Log.d("WHATcheckInReq", checkInReq.toString())
        lifecycleScope.launch {
            viewModel.visitsIntent.send(
                Visits2Intent.CheckIn(
                    checkInReq
                )
            )
        }
    }

    private fun navigateToGpsVisit(
        item: CustomerVisitPlan,
        checkIn: String,
        currentTime: String,
        checkInReq: CheckInGPSReq
    ) {
        val navController = findNavController()

        // Prevent navigating from TelephoneVisitFragment
        if (navController.currentDestination?.id != R.id.visitsFragment) {
            Log.e(
                "NAVIGATION",
                "Navigation ignored. Current destination = " +
                        "${navController.currentDestination?.label}"
            )
            return
        }

        val jsonCheckInReq = Gson().toJson(checkInReq)

        val result = calculateTimeDifference(
            checkIn,
            currentTime
        )

        val bundle = Bundle().apply {
            Log.d("WHAT", "${item.customer_code}")
            Log.d("WHAT", "${item.customer_order_type}")

            putString("customerName", item.customer_name)
            putString("customerCode", item.customer_code)
            putString("siteAddress", item.customer_address)
            putString(
                "customerPartySiteId",
                item.customer_party_site_id
            )
            putString("saleType", item.customer_order_type)
            putDouble("customerLatitude", item.customer_latitude)
            putDouble("customerLongitude", item.customer_longitude)
            putInt("validGpsRange", item.valid_gps_range)
            putString("visitWithUserId", item.visit_with_user_id)
            putString("visitWithName", item.visit_with_name)
            putString("checkIn", checkIn)
            putString("currentTime", currentTime)

            putLong("hours", result.hours)
            putLong("minutes", result.minutes)
            putLong("seconds", result.seconds)

            putString("checkInReq", jsonCheckInReq)
        }

        navController.navigate(
            R.id.toGpsVisit,
            bundle
        )
    }

    private fun setRecycler(
        list: MutableList<CustomerVisitPlan>
    ) {
        if (list.size == 0) {
            binding.llZeroState.visibility = View.VISIBLE
            binding.rv.visibility = View.GONE
        } else {
            binding.llZeroState.visibility = View.GONE
            binding.rv.visibility = View.VISIBLE
        }
        val adapter = Visits2Adapter(object : Visits2Adapter.OnItemClickListener {
            override fun onClick(item: CustomerVisitPlan) {
                clickedVisit = item
                checkIn(0, item)
            }

            override fun onLocationClick(item: CustomerVisitPlan) {
                Log.d("Visits", "Location clicked: ${item.customer_name}")
                openLocationInMap(
                    requireContext(), item.customer_latitude, item.customer_longitude
                )
            }
        })

        adapter.setList(list)

        binding.rv.layoutManager =
            LinearLayoutManager(
                requireContext(),
            )

        binding.rv.adapter = adapter
        binding.rv.itemAnimator = DefaultItemAnimator()
        binding.rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {

            override fun onScrolled(
                recyclerView: RecyclerView,
                dx: Int,
                dy: Int
            ) {
                val layoutManager = recyclerView.layoutManager as LinearLayoutManager

                binding.swipeRefresh.isEnabled =
                    layoutManager.findFirstCompletelyVisibleItemPosition() == 0
            }
        })
    }

//    override fun onResume() {
//        super.onResume()
//    }

    override fun onDestroyView() {
        super.onDestroyView()
        isStartVisitDialogShowsUp = false
    }

    override fun onDestroy() {
        super.onDestroy()
        isStartVisitDialogShowsUp = false
    }

    private fun setupKeyboardInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.swipeRefresh) { view, insets ->
            val imeInsets = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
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

    @RequiresPermission(
        allOf = [
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ]
    )
    override fun onResume() {
        super.onResume()

        isStartVisitDialogShowsUp = false

        RequestPermission().enableLocation(requireActivity())
        RequestPermission().permissionCheck(requireActivity())
        viewModel.getCurrentLocation(
            customerLatitude = customerLatitude,
            customerLongitude = customerLongitude
        )
        DefaultLocationClient(
            requireContext(),
            null
        ).checkGpsOpened(requireActivity())
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopLocationUpdates()
        Intent(requireContext(), GetLocationService::class.java).apply {
            action = GetLocationService.ACTION_STOP
            requireActivity().startService(this)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding =
            DataBindingUtil.inflate(
                layoutInflater,
                R.layout.fragment_visits2,
                container,
                false
            )
        return binding.root
    }

}