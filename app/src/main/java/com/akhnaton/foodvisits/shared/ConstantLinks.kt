package com.akhnaton.foodvisits.shared

object ConstantLinks {

    const val BASE_URL = "https://preweb.atr-eg.com/sales_backend/" //OUTSIDE_COMPANY
//       const val BASE_URL = "https://sales.atr-eg.com/sales_backend/" // Prod
//   const val BASE_URL = "http://10.42.151.27/" // Old_Test
//    const val BASE_URL = "http://10.42.151.27/sales_backend/" //Test

    const val PROD_BASE_URL = "https://sales.atr-eg.com/sales_backend/" // Prod

    fun isProd(): Boolean {
        return BASE_URL.contains("sales.atr-eg.com/sales_backend")
    }

    //ENDPOINTS
    const val LOGIN_ENDPOINT = "Auth/login"
    const val GET_SALES_AND_CUSTOMER_TYPES_ENDPOINT = "Personalization/getSalesAndCustomerTypes"
    const val GET_CUSTOMERS_ENDPOINT = "Customer/getCustomers"
    const val GET_CUSTOMER_DATA_ENDPOINT = "Customer/getCustomerData"
    const val VISITS_SELECT_ENDPOINT = "Visit/visitsSelect"
    const val CHECK_IN_ENDPOINT = "Visit/checkIn"
    const val DIAL_OUTBOUND_ENDPOINT = "ucm/dialOutbound"
    const val SAVE_VISIT_ENDPOINT = "visit/saveVisit"
    const val GET_START_ORDER_DATA_ENDPOINT = "Order/getStartOrderData"
    const val SAVED_ORDER_ENDPOINT = "Order/saveOrder"
    const val GET_VISIT_PLAN = "visit/getVisitPlan"
    const val GET_LIST = "order/getList"
    const val DELETE_ORDER = "order/deleteOrder"
    const val GET_ITEMS = "order/getItems"
    const val EDIT_ORDER = "Order/editOrder"
    const val GET_ITEMS_DETAILS = "Order/getItemsDetails"
    const val SCAN_ITEMS_ENDPOINT = "order/scanItems"
    const val GET_PRICE_LISTS = "Order/getPriceLists"
    const val START_RETURN_DATA = "Return/startReturnData"
    const val SAVE_RETURN = "Return/saveReturn"
    const val GET_SALES_MAN = "Customer/getSalesMan"
    const val COPY_DAY_PLAN = "Visit/copyDayPlan"
    const val GET_ALL_USERS = "user/getAllUsers"
    const val CREATE_TICKET = "Ticket/CreateTicket"
    const val PROMOTER_GET_ITEM_DATA = "Promoter/getItemData"
    const val PROMOTER_SAVE_STOCK = "Promoter/saveStock"
    const val REFRESH_TOKEN = "Auth/refresh_token"
    const val GET_CARD = "invoice/getPrintInvoicesList"
    const val GET_CARDDETAILS = "invoice/getPrintInvoiceDetails"
    const val GET_SALES_AND_CUSTOMER_TYPES = "Personalization/getSalesAndCustomerTypes"
    const val GET_LINES = "Personalization/getLines"
    const val GET_MAIN_CUSTOMERS_LINE = "visit/getMainCustomersLine"
    const val GET_USER_AREAS = "visit/getUserAreas"
    const val POST_PERSON_CODING = "Customer/createNewCustomer"
    const val NATIONAL_ID_SCAN = "NationalId/scan"
    const val GET_MONTHLY_VISITS = "Visit/getMonthlyVisits"
    const val UPDATE_VISIT = "Visit/updateSetupPlanDetail"
    const val DELETE_VISIT = "Visit/deleteVisitPlan"
    const val ADD_VISIT_PLAN = "Personalization/getSalesAndCustomerTypes"
    const val GET_LINE_VISIT = "visit/getLines"
    const val GET_VISIT_CUSTOMERS = "Customer/getVisitCustomers"
    const val SAVE_VISIT_PLAN = "Visit/saveSetupPlan"
    const val COPY_PLAN = "Visit/copyPlan"
    const val GET_PENDING_VISITS_ENDPOINT = "Visit/getPendingVisitsForApproval"
    const val APPROVE_VISITS_ENDPOINT = "Visit/approveVisits"
    const val GET_TODAY_UNIFIED_VISITS = "visit/getTodayUnifiedVisits"
    const val SAVE_UNIFIED_VISIT_RESULT = "visit/saveUnifiedVisitResult"

    const val SEARCH_CUSTOMERS = "visit/searchCustomers"
    const val GET_BUNDLE_REJECT_REASONS = "visit/getBundleRejectReasons"
    const val SAVE_BUNDLE_VISIT = "visit/saveBundleVisit"
    const val GET_CHART_INFO = "chartInfo/GetUserSellAndPlanValue"

    const val GET_RETURN_ITEMS = "Return/getReturnItems"
    //----------------------------------------------------------------------------------------------

    private const val ROUTS_API = "web_food_visit/routes.php" // prod

    //    private const val ROUTS_API = "test_web_food/routes.php" // test
    const val APP_SETTING = "$ROUTS_API?path=get_app_settings"
    const val LOGIN_PATH = "$ROUTS_API?path=login"
    const val CHART_PATH = "$ROUTS_API?path=user_chart_info"
    const val TICKET_SYSTEM = "$ROUTS_API?path=create_new_ticket"

    const val FOOD_ORDER = "$ROUTS_API?path=get_food_invoices_list"
    const val FOOD_ORDER_DETAILS = "$ROUTS_API?path=get_food_invoice_details"

    const val VISITS_PATH = "$ROUTS_API?path=get_user_order_type"
    const val VISIT_PLAN = "$ROUTS_API?path=get_visit_plan"
    const val CUSTOMER_TYPE = "$ROUTS_API?path=get_user_customer_type"
    const val LINES = "$ROUTS_API?path=get_user_lines"
    const val CUSTOMER_LINE = "$ROUTS_API?path=get_main_customers_line"
    const val CUSTOMERS_SITE = "$ROUTS_API?path=get_customers_sites_by_customer_code"
    const val SAVE_VISIT = "$ROUTS_API?path=save_visit"
    const val CUSTOMER_PAYMENT = "$ROUTS_API?path=get_customer_payment_terms"
    const val GENERATE_ORDER_NUMBER =
        "$ROUTS_API?path=generate_and_validate_user_customer_before_crate_order"
    const val GET_CATEGORIES = "$ROUTS_API?path=get_categories_based_on_order_type"
    const val GET_PRODUCT = "$ROUTS_API?path=get_products_based_on_sub_categories"
    const val SEND_ORDER = "$ROUTS_API?path=create_new_order"
    const val SAVE_ORDER_PENDING = "$ROUTS_API?path=save_order"
    const val SAVED_ORDER = "$ROUTS_API?path=get_saved_order_products"

    // Add New Customer
    const val ADD_CUSTOMER = "$ROUTS_API?path=create_new_customer"

    //Order History
    const val ORDER_HISTORY = "$ROUTS_API?path=get_orders_history"
    const val ORDER_HISTORY_DETAILS = "$ROUTS_API?path=get_orders_history_details"
    const val DELIVERY_PRINT = "$ROUTS_API?path=print_food_invoice"

    // Promoters
    const val PROMOTER_GET_ITEMS = "$ROUTS_API?path=get_item_data"
    const val PROMOTER_SUBMIT_ITEMS = "$ROUTS_API?path=stock_item"
    const val PROMOTER_INSERT_DETAILS = "$ROUTS_API?path=insertDayDetailsPerClient"
    const val PROMOTER_SEND_COMPETITORS = "Promoter/sendCompetitors"
    const val PROMOTER_UPLOAD_IMAGE = "Promoter/uploadImage"
    const val PROMOTER_COMPETITOR_LIST = "Promoter/getCompetitorList"
    const val ROUTE_KEY =
        "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6IjQ2NzU1NjY3NjYxZjQ5MjliMzlhNmU3N2RhNTQwYmYyIiwiaCI6Im11cm11cjY0In0="
    const val ROUTE_KEY2 =
        "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6IjRlMmQ4YmFlM2QwYTRlY2RhZjRhNmQ2NDY0MzI3OWU0IiwiaCI6Im11cm11cjY0In0="


    // supervisor
    const val SUPER_ORDER_LIST = "$ROUTS_API?path=super_order_list"
    const val SUPER_ORDER_REJECT = "$ROUTS_API?path=super_order_reject"
    const val SUPER_ORDER_DETAILS = "$ROUTS_API?path=super_order_details"
    const val SUPER_CHECK_CREDIT_LIMIT = "$ROUTS_API?path=super_check_credit_limit"
    const val SUPER_GET_CREDIT_LIMIT_DETAILS = "$ROUTS_API?path=super_get_credit_limit_details"
    const val SUPER_SEND_CREDIT_LIMIT_DETAILS = "$ROUTS_API?path=super_send_credit_limit_details"
    const val SUPER_CHECK_QOUTA = "$ROUTS_API?path=super_approve_qouta"
    const val SUPER_APPROVE_ORDER = "$ROUTS_API?path=super_approve_order"

    const val ADD_FOOD_CUST_API = "$ROUTS_API?path=add_food_cust_api"
    const val GET_GOVERNMENT = "$ROUTS_API?path=get_user_areas"

}