package com.webapp.skuad.ui.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.SurfaceRequest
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.ButtonVariant
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.component.header.TopBar
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.awaitCancellation
import androidx.camera.core.Preview as CameraUseCasePreview

@Composable
fun ScanCameraScreen(
    scanMode: ScanMode,
    onBack: () -> Unit,
    onManualInputClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    val context = LocalContext.current
    fun isGranted() = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    var hasPermission by remember { mutableStateOf(isGranted()) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    //화면에 들어 왔을 때 한번
    LaunchedEffect(Unit) {
        if (!hasPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    //설정에서 허용하고 돌아온 경우 다시 확인
    LifecycleResumeEffect(Unit) {
        hasPermission = isGranted()
        onPauseOrDispose { }
    }

    //Content
    ScanCameraContent(
        context = context,
        scanMode = scanMode,
        hasPermission = hasPermission,
        onBack = onBack,
        onManualInputClick = onManualInputClick,
        modifier = modifier,
    )
}

@Composable
fun ScanCameraContent(
    context: Context,
    scanMode: ScanMode,
    onBack: () -> Unit,
    hasPermission: Boolean,
    onManualInputClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    var torchOn by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SkuadTheme.colors.surface)
    ) {

        //헤더
        TopBar(
            title = stringResource(if (scanMode == ScanMode.Arrival) R.string.home_arrival_check else R.string.home_usage_check),
            onBack = onBack
        )

        //안내
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (scanMode == ScanMode.Arrival) SkuadTheme.colors.primary
                    else SkuadTheme.colors.usage
                )
                .heightIn(min = 40.dp)
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {

            Icon(
                painter = painterResource(
                    if (scanMode == ScanMode.Arrival) R.drawable.ic_arrival
                    else R.drawable.ic_use
                ),
                contentDescription = null,
                tint = SkuadTheme.colors.onPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(if (scanMode == ScanMode.Arrival) R.string.home_arrival_check else R.string.home_usage_check),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.BodyStrong
            )
            Text(
                text = "· " + stringResource(if (scanMode == ScanMode.Arrival) R.string.scan_arrival_subtitle else R.string.scan_usage_subtitle),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Caption
            )
        }

        // 카메라
        if (hasPermission) {

            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false) // 작은 화면에서는 줄어들게
                        .fillMaxWidth()
                        .padding(start = Spacing.md, end = Spacing.md, top = Spacing.xxs)
                        .height(400.dp)
                        .clip(Radius.shape)
                        .background(SkuadTheme.colors.text)
                ) {
                    //카메라
                    ScanCameraPreview(torchOn = torchOn, modifier = Modifier.fillMaxSize())
                    //손전등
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
                            .height(48.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_torch),
                            contentDescription = null,
                            Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(Spacing.xxs))
                        Text(stringResource(R.string.scan_torch))
                    }

                    //가이드
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.lg), // 네모와 문구 간격
                    ) {
                        Box(
                            Modifier
                                .size(width = 260.dp, height = 120.dp)
                                .border(2.dp, SkuadTheme.colors.onPrimary, Radius.shape),
                        )
                        Text(
                            text = stringResource(R.string.scan_guide),
                            color = SkuadTheme.colors.onPrimary,
                            style = SkuadTypography.Body,
                        )
                    }
                }

                //안내 문구
                Text(
                    text = stringResource(
                        if (scanMode == ScanMode.Arrival) R.string.scan_arrival_hint else R.string.scan_usage_hint
                    ),
                    color = SkuadTheme.colors.textSecondary,
                    style = SkuadTypography.Body,
                    modifier = Modifier.padding(Spacing.md),
                )
            }

            //TODO : 스캔 결과

            //직접 입력
            SkuadButton(
                text = stringResource(R.string.scan_manual_input),
                onClick = onManualInputClick,
                variant = ButtonVariant.Outline,
                icon = R.drawable.ic_keyboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md)
                    .padding(bottom = Spacing.lg),
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically)
            ) {
                Text(text = stringResource(R.string.scan_permission_denied_info))
                SkuadButton(
                    text = stringResource(R.string.scan_permission_open_settings),
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts(
                                    "package", context.packageName,
                                    null
                                )
                            )
                        )
                    }
                )
            }
        }

    }
}

@Composable
fun ScanCameraPreview(torchOn: Boolean, modifier: Modifier = Modifier) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(context)
        val preview = CameraUseCasePreview.Builder().build().apply {
            setSurfaceProvider { surfaceRequest = it }
        }

        try {
            //화면에 있는 동안 유지
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview
            )
            awaitCancellation()
        } finally {
            // 화면을 나가면 카메라 언바인드
            cameraProvider.unbind(preview)
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.cameraControl?.enableTorch(torchOn)
    }

    surfaceRequest?.let {
        CameraXViewfinder(
            surfaceRequest = it,
            implementationMode = ImplementationMode.EMBEDDED,
            modifier = modifier
        )
    }
}

@Preview(name = "도착 확인")
@Composable
private fun ScanCameraArrivalPreview() {
    SkuadTheme {
        ScanCameraContent(
            context = LocalContext.current,
            scanMode = ScanMode.Arrival,
            onBack = {},
            hasPermission = true,onManualInputClick = {},
        )
    }
}


@Preview(name = "현장 사용")
@Composable
private fun ScanCameraUsagePreview() {
    SkuadTheme {
        ScanCameraContent(
            context = LocalContext.current,
            scanMode = ScanMode.Usage,
            onBack = {},
            hasPermission = true, onManualInputClick = {},
        )
    }
}


@Preview(name = "도착 확인")
@Composable
private fun ScanCameraArrivalPreview_permissionDenied() {
    SkuadTheme {
        ScanCameraContent(
            context = LocalContext.current,
            scanMode = ScanMode.Arrival,
            onBack = {},
            hasPermission = false,
            onManualInputClick = {},
        )
    }
}
