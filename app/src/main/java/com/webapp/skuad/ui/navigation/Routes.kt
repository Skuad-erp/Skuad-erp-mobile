package com.webapp.skuad.ui.navigation

import com.webapp.skuad.ui.component.TabNavigation
import com.webapp.skuad.ui.scan.ScanMode
import kotlinx.serialization.Serializable

// 그래프
@Serializable data object AuthGraph
@Serializable data object MainGraph

// 온보딩 / 계정
@Serializable data object Splash
@Serializable data object Login
@Serializable data class PasswordChange(val forced: Boolean)   // 강제 / 자율

// 메인 (탭)
@Serializable data object Home
@Serializable data object Scan
@Serializable data object Stock
@Serializable data object MyPage

// 스캔 카메라: mode로 도착 확인 / 현장 사용 구분
@Serializable data class ScanCamera(val mode: ScanMode , val orderNo : String? = null )
@Serializable data class ScanManualInput(val mode: ScanMode)
// draftId: 임시 저장에서 열었을 때 그 기록 (입력값과 requestId를 이어 씀)
@Serializable data class UsageConfirm(val sku: String, val draftId: String? = null)
@Serializable data object Drafts


// 발주 요청
@Serializable data object OrderList
@Serializable data object OrderRegister
@Serializable data class OrderDetail(val orderNo: String)

// 탭 → 이동할 라우트
fun TabNavigation.toRoute(): Any = when (this) {
    TabNavigation.Home -> Home
    TabNavigation.Scan -> Scan
    TabNavigation.Stock -> Stock
    TabNavigation.Order -> OrderList
}

// sku 없으면 전체 이력 (홈 메뉴), 있으면 그 부품으로 검색된 상태 (재고 상세)
@Serializable data class StockHistory(val sku: String? = null)
