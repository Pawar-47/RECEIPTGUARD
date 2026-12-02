package com.receiptguard.ui.navigation

/** Every destination in the app. Arguments are appended by the helpers at the bottom. */
object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PURCHASES = "purchases"
    const val DEADLINES = "deadlines"
    const val CLAIMS = "claims"
    const val SEARCH = "search"

    const val ADD_PURCHASE = "add-purchase"
    const val EDIT_PURCHASE = "edit-purchase/{purchaseId}"
    const val PURCHASE_DETAILS = "purchase/{purchaseId}"
    const val SCANNER = "scanner"
    const val OCR_REVIEW = "ocr-review"
    const val DEADLINE_FORM = "deadline-form/{purchaseId}"
    const val CLAIM_DETAILS = "claim/{claimId}"
    const val CLAIM_FORM = "claim-form/{purchaseId}"
    const val WARRANTY_DETAILS = "warranty/{warrantyId}"
    const val WARRANTY_FORM = "warranty-form/{purchaseId}"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val PRO = "pro"

    const val ARG_PURCHASE_ID = "purchaseId"
    const val ARG_CLAIM_ID = "claimId"
    const val ARG_WARRANTY_ID = "warrantyId"

    val topLevel = setOf(HOME, PURCHASES, DEADLINES, CLAIMS, SEARCH)

    fun editPurchase(id: Long) = "edit-purchase/$id"
    fun purchase(id: Long) = "purchase/$id"
    fun deadlineForm(purchaseId: Long) = "deadline-form/$purchaseId"
    fun claim(id: Long) = "claim/$id"
    fun claimForm(purchaseId: Long) = "claim-form/$purchaseId"
    fun warranty(id: Long) = "warranty/$id"
    fun warrantyForm(purchaseId: Long) = "warranty-form/$purchaseId"
}
