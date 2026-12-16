package com.webapp.skuad.ui.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.camera2.interop.cameraId
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size as ViewSize
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.webapp.skuad.BuildConfig
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.EmptyState
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.awaitCancellation
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max
import androidx.camera.core.Preview as CameraUseCasePreview

private const val BEEP_MILLIS = 100

// 스캔 화면 공용 카메라: 권한 요청, 프리뷰, 손전등, 바코드 안내 네모
@Composable
fun ScanCameraView(
    compact: Boolean,
    modifier: Modifier = Modifier,
    onScanned: (String) -> Unit = {},
    paused: Boolean = false,
) {
    val context = LocalContext.current
    // 프리뷰에서는 권한을 확인할 수 없어 허용된 모습으로 그림
    val inPreview = LocalInspectionMode.current
    fun isGranted() = inPreview ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED

    var hasPermission by remember { mutableStateOf(isGranted()) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    val torchState =
        stringResource(if (torchOn) R.string.scan_torch_on else R.string.scan_torch_off)
    var cameraFailed by remember { mutableStateOf(false) }
    var scanFailed by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    //TEST
    var boundGuide by remember { mutableStateOf(Rect.Zero) }
    var boundCamera by remember { mutableStateOf(Rect.Zero) }

    // 화면에 들어왔을 때 한 번
    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }
    // 설정에서 허용하고 돌아온 경우 다시 확인
    LifecycleResumeEffect(Unit) {
        hasPermission = isGranted()
        onPauseOrDispose { }
    }

    val area = modifier
        .fillMaxWidth()
        .padding(start = Spacing.md, end = Spacing.md, top = Spacing.xxs)
        .height(if (compact) 300.dp else 400.dp)

    if (!hasPermission) {
        CameraNotice(modifier = area) {
            EmptyState(
                title = stringResource(R.string.scan_permission_title),
                description = stringResource(R.string.scan_permission_denied_info),
                actionText = stringResource(R.string.scan_permission_open_settings),
                onAction = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        }
        return
    }

    if (cameraFailed) {
        CameraNotice(modifier = area) {
            EmptyState(
                title = stringResource(R.string.scan_camera_unavailable),
                description = stringResource(R.string.scan_camera_unavailable_desc),
            )
        }
        return
    }

    Box(
        modifier = area
            .clip(Radius.shape)
            .background(SkuadTheme.colors.text),
    ) {
        // 프리뷰에는 카메라가 없어서 연결을 시도하지 않음
        if (!inPreview) {
            ScanCameraPreview(
                torchOn = torchOn,
                onError = { cameraFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { boundCamera = it.boundsInRoot() },
                onScanned = onScanned,
                onScanFailed = { scanFailed = it },
                paused = paused,
                guideBounds = { boundGuide },
                cameraBounds = { boundCamera },
            )
        }

        // 손전등
        OutlinedButton(
            onClick = { torchOn = !torchOn },
            shape = Radius.shape,
            border = BorderStroke(1.dp, SkuadTheme.colors.textHint),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SkuadTheme.colors.text,
                contentColor = SkuadTheme.colors.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = Spacing.sm),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Spacing.sm)
                .height(48.dp)
                .semantics { stateDescription = torchState },
        ) {
            Icon(
                painter = painterResource(if (torchOn) R.drawable.ic_torch_on else R.drawable.ic_torch),
                contentDescription = stringResource(R.string.scan_torch),
                modifier = Modifier.size(width = 20.dp, height = 24.dp),
            )
        }

        // 가이드
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            // 네모와 문구 간격
            verticalArrangement = Arrangement.spacedBy(if (compact) Spacing.sm else Spacing.lg),
        ) {
            Box(
                Modifier
                    .size(width = 260.dp, height = if (compact) 90.dp else 120.dp)
                    .border(2.dp, SkuadTheme.colors.onPrimary, Radius.shape)
                    .onGloballyPositioned { boundGuide = it.boundsInRoot() },
            )
            Text(
                text = stringResource(if (scanFailed) R.string.scan_fail_title else R.string.scan_arrival_hint),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Body,
            )
        }
    }
}

// 카메라를 못 띄울 때 카메라 자리에 보여주는 안내 상자
@Composable
private fun CameraNotice(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(Radius.shape)
            .background(SkuadTheme.colors.surfaceReadonly)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

// 후면 렌즈를 묶어 둔 기기는 거리에 따라 렌즈가 저절로 바뀌어 화면이 튐. 센서가 가장 큰 렌즈(메인)로 고정함
// 렌즈가 하나이거나 구분하지 못하면 기본 후면 카메라 그대로
private fun mainBackLensSelector(provider: ProcessCameraProvider): CameraSelector {
    return try {
        // 렌즈가 어느 후면 카메라 묶음에 속하는지도 함께 기억함
        val lenses = provider.availableCameraInfos
            .filter { it.lensFacing == CameraSelector.LENS_FACING_BACK }
            .flatMap { parent -> parent.physicalCameraInfos.map { parent to it } }
        val (parent, main) = lenses.maxByOrNull { sensorArea(it.second) }
            ?: return CameraSelector.DEFAULT_BACK_CAMERA
        if (lenses.size < 2 || sensorArea(main) <= 0f) return CameraSelector.DEFAULT_BACK_CAMERA
        CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .addCameraFilter { infos -> infos.filter { it.cameraId == parent.cameraId } } // 렌즈가 속한 카메라 묶음만
            .setPhysicalCameraId(main.cameraId)
            .build()
    } catch (e: Exception) {
        Log.w("ScanCamera", "main lens not found, use default", e)
        CameraSelector.DEFAULT_BACK_CAMERA
    }
}


private fun sensorArea(info: CameraInfo): Float {
    val size = info.cameraCharacteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    return (size?.width ?: 0f) * (size?.height ?: 0f)
}

@Composable
private fun ScanCameraPreview(
    torchOn: Boolean,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
    onScanned: (String) -> Unit = {},
    onScanFailed: (Boolean) -> Unit = {},
    paused: Boolean = false,
    guideBounds: () -> Rect,
    cameraBounds: () -> Rect,
) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val currentOnScanned by rememberUpdatedState(onScanned)
    val currentPaused by rememberUpdatedState(paused)
    val currentOnScanFailed by rememberUpdatedState(onScanFailed)
    val haptic = LocalHapticFeedback.current

    val areaInCamera =
        guideBounds().translate(-cameraBounds().topLeft) // 카메라 영역 안에서의 가이드 영역의 위치(px)

    LaunchedEffect(lifecycleOwner) {

        val scanner = BarcodeScanning.getClient()
        var closed = false // 화면을 나간 뒤에 도착하는 인식 결과는 버림
        // 알림 음량을 따라 무음 모드에서는 소리가 나지 않음. 만들지 못하는 기기에서는 진동만
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, ToneGenerator.MAX_VOLUME) }
            .onFailure { Log.w("ScanCamera", "tone unavailable", it) }
            .getOrNull()
        fun newAnalysis() =
            barcodeAnalysis(
                context,
                scanner,
                { closed || currentPaused },
                guideBounds,
                cameraBounds,
                { currentOnScanFailed(it) },
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm) // 읽은 순간을 알림
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP, BEEP_MILLIS)
                currentOnScanned(it)
            }

        var analysis = newAnalysis()
        // 좌표 변환은 프리뷰와 분석 영상의 비율이 같다고 가정하므로 둘 다 4:3으로 맞춤
        fun newPreview() = CameraUseCasePreview.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .build(),
            )
            .build()
            .apply { setSurfaceProvider { surfaceRequest = it } }

        var preview = newPreview()
        var cameraProvider: ProcessCameraProvider? = null

        // 후면 카메라가 없거나 연결에 실패해도 앱은 두고 안내만 함
        try {
            cameraProvider = ProcessCameraProvider.awaitInstance(context)
            // 화면에 있는 동안 유지
            camera = try {
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    mainBackLensSelector(cameraProvider),
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Log.w("ScanCamera", "main lens bind failed, use default", e)
                preview = newPreview() // 실패한 Preview에는 렌즈 지정이 남아 있어 새로 만듦
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e // 화면을 나갈 때의 정상 취소
        } catch (e: Exception) {
            Log.w("ScanCamera", "camera bind failed", e)
            onError()
        } finally {
            closed = true
            // 화면을 나가면 카메라 언바인드
            cameraProvider?.unbind(preview, analysis)
            scanner.close()
            tone?.release()
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.cameraControl?.enableTorch(torchOn)
    }

    surfaceRequest?.let {
        CameraXViewfinder(
            surfaceRequest = it,
            // EMBEDDED는 잘라 채울 때 프리뷰가 위로 밀려 인식 영역과 어긋남
            implementationMode = ImplementationMode.EXTERNAL,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalGetImage::class)
private fun barcodeAnalysis(
    context: Context,
    scanner: BarcodeScanner,
    isPaused: () -> Boolean,
    guideBounds: () -> Rect, // 흰 네모 위치(px, 화면 기준)
    cameraBounds: () -> Rect, // 카메라 영상 위치(px, 화면 기준)
    onScanFailed: (Boolean) -> Unit, // 분석에 실패하면 true, 다시 성공하면 false
    onScanned: (String) -> Unit
): ImageAnalysis {

    var lastCode: String? = null
    var lastSeenAt = 0L
    val holdFilter = HoldFilter()
    // 기본 해상도(640x480)는 작은 바코드를 읽기에 낮음
    val resolution = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
        .setResolutionStrategy(
            ResolutionStrategy(
                Size(1280, 720),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
            )
        ).build()


    return ImageAnalysis.Builder().setResolutionSelector(resolution).build().apply {
        setAnalyzer(ContextCompat.getMainExecutor(context)) { proxy ->

            val image = proxy.image

            val rotated = proxy.imageInfo.rotationDegrees % 180 != 0
            val width = if (rotated) proxy.height else proxy.width
            val height = if (rotated) proxy.width else proxy.height

            // 일시정지 중에는 프리뷰는 두고 분석만 건너뜀
            if (isPaused() || image == null) return@setAnalyzer proxy.close()
            scanner.process(InputImage.fromMediaImage(image, proxy.imageInfo.rotationDegrees))
                .addOnSuccessListener { barcodes ->
                    // 인식하는 사이에 일시정지됐으면 결과를 버림
                    if (isPaused()) return@addOnSuccessListener
                    onScanFailed(false)

                    val camera = cameraBounds()
                    val area = toImageRect(
                        guideBounds().translate(-camera.topLeft),
                        camera.size,
                        width,
                        height
                    )
                    val inside = barcodes.filter {
                        val box = it.boundingBox ?: return@filter false
                        // 가로는 전체가 가이드 안, 세로는 중심만 확인
                        val y = box.exactCenterY()
                        area.contains(Offset(box.left.toFloat(), y)) &&
                            area.contains(Offset(box.right.toFloat(), y))
                    }

                    val code = inside.firstNotNullOfOrNull {
                        it.rawValue
                    } ?: return@addOnSuccessListener
                    val now = SystemClock.elapsedRealtime()
                    if (!holdFilter.isHeld(code, now)) return@addOnSuccessListener
                    if (code != lastCode || now - lastSeenAt > 3_000) {
                        if (BuildConfig.DEBUG) Log.d("SCAN_CAMERA", "barcodeAnalysis: $code")
                        onScanned(code)
                        lastCode = code
                        lastSeenAt = now
                    }
                }
                .addOnFailureListener {
                    Log.w("SCAN_CAMERA", "Barcode scan Failed", it)
                    if (!isPaused()) onScanFailed(true)
                }
                .addOnCompleteListener { proxy.close() }
        }
    }
}

// area: 카메라 안에서의 가이드(화면으로 보이는, px) → 분석 이미지에서의 영역, px
private fun toImageRect(area: Rect, cameraSize: ViewSize, imageWidth: Int, imageHeight: Int): Rect {
    val scale =
        max(cameraSize.width / imageWidth, cameraSize.height / imageHeight) // 분석 이미지가 화면에서 확대된 비율

    fun x(viewX: Float) =
        (viewX - cameraSize.width / 2) / scale + imageWidth / 2f     //중심으로 부터 얼마나 떨어져 있는지 -> 스케일 변환 + 원본의 중심 좌표

    fun y(viewY: Float) = (viewY - cameraSize.height / 2) / scale + imageHeight / 2f
    return Rect(x(area.left), y(area.top), x(area.right), y(area.bottom))
}

// 카메라 영상은 프리뷰에 안 나오고 손전등 · 안내 네모만 보임
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ScanCameraViewPreview() {
    SkuadTheme {
        Column {
            ScanCameraView(compact = false)
            ScanCameraView(compact = true)
        }
    }
}
