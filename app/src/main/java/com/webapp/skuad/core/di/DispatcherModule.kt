package com.webapp.skuad.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

// IO용 Dispatcher 이름표.
// Dispatchers.IO / Default 둘 다 타입이 CoroutineDispatcher라서 Hilt가 구분할 수 있게 붙임.
// 주는 쪽(@Provides)과 받는 쪽(생성자 파라미터) 양쪽에 같은 이름표를 달아야 함
@Qualifier
@Retention(AnnotationRetention.BINARY) // Hilt가 컴파일 때 읽어야 해서 컴파일 결과물에 남김
annotation class IoDispatcher

// 코루틴 Dispatcher를 앱 전체에 주입.
// 코드에서 Dispatchers.IO를 직접 쓰지 않고 주입받으면, 테스트에서 TestDispatcher로 바꿔 끼울 수 있음
@Module
@InstallIn(SingletonComponent::class) // 앱 전체 범위: Repository · ViewModel 어디서든 받을 수 있음
object DispatcherModule {
    // 파일 · 암호화(Keystore)처럼 기다리는 작업용.
    // Retrofit · Room · DataStore의 suspend 함수는 내부에서 알아서 처리하므로 감쌀 필요 없음
    @Provides
    @IoDispatcher
    fun io(): CoroutineDispatcher = Dispatchers.IO
}
