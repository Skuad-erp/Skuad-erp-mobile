package com.webapp.skuad.ui.scan

import androidx.annotation.Keep

// 화면 이동 경로의 인자라서 난독화로 이름이 바뀌면 릴리스에서 앱이 시작하자마자 꺼짐
@Keep
enum class ScanMode { Arrival, Usage }
